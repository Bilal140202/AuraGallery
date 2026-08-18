package com.auragallery.app.ai

import android.content.Context
import android.graphics.Bitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import com.auragallery.app.data.local.entity.EmbeddingEntity
import java.io.File
import java.io.FileInputStream
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * On-device CLIP engine for AuraGallery.
 *
 * Wraps two TensorFlow Lite interpreters:
 *   - **clip_image_encoder.tflite**: 224×224 RGB bitmap → 512-dim image embedding.
 *   - **clip_text_encoder.tflite**:  77-token int32 input   → 512-dim text embedding.
 *
 * Both heads share the same 512-dim output space so that dot(image, text)
 * ≈ cosine similarity between a photo and a natural-language description.
 *
 * Model resolution order (first hit wins):
 *   1. Internal storage (`context.filesDir/clip_*.tflite`) — downloaded on first run
 *      by [ModelDownloader]. This is the default path.
 *   2. Bundled in APK assets (`assets/clip_*.tflite`) — for distribution variants
 *      that ship the models pre-installed.
 *   3. Hash-based fallback embedding — only when neither is present. The fallback
 *      keeps the rest of the pipeline (Room, vector search, UI) exercisable in CI.
 *
 * All public functions are safe to call from the main thread — they internally
 * switch to Dispatchers.Default. The TFLite Interpreter itself is NOT thread-safe,
 * so every call is serialized through a synchronized block on [interpreterLock].
 *
 * Battery and thermal notes:
 *   - We use the GPU delegate only when the device is on the CompatibilityList.
 *     Otherwise we fall back to the XNNPACK CPU delegate (default for TFLite 2.16+).
 *   - We pre-warm the interpreter on first indexing batch, not on app start,
 *     so the splash screen doesn't block on model loading.
 */
@Singleton
class ClipEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val modelDownloader: ModelDownloader,
) {
    private val interpreterLock = Any()

    @Volatile private var imageInterpreter: Interpreter? = null
    @Volatile private var textInterpreter: Interpreter? = null
    @Volatile private var gpuDelegate: GpuDelegate? = null
    @Volatile private var modelAvailable: Boolean? = null

    val isModelAvailable: Boolean
        get() {
            modelAvailable?.let { return it }
            // A model is "available" if we have it on disk OR bundled in assets.
            val available = modelDownloader.isModelAvailable() || bundledAssetsExist()
            modelAvailable = available
            return available
        }

    private fun bundledAssetsExist(): Boolean = runCatching {
        context.assets.openFd(ModelDownloader.IMAGE_MODEL_FILENAME).use { it.length > 0 } &&
            context.assets.openFd(ModelDownloader.TEXT_MODEL_FILENAME).use { it.length > 0 }
    }.getOrDefault(false)

    /** Encode a Bitmap into a pre-normalised 512-dim image embedding. */
    suspend fun encodeImage(bitmap: Bitmap): FloatArray = withContext(Dispatchers.Default) {
        if (!isModelAvailable) return@withContext fallbackImageEmbedding(bitmap)

        synchronized(interpreterLock) {
            val interp = getOrLoadImageInterpreter()
                ?: return@withContext fallbackImageEmbedding(bitmap)
            val input = preprocessBitmap(bitmap)
            val output = Array(1) { FloatArray(EmbeddingEntity.DIM) }
            interp.run(input, output)
            VectorMath.normalizeL2(output[0])
        }
    }

    /** Encode a natural-language string into a pre-normalised 512-dim text embedding. */
    suspend fun encodeText(text: String): FloatArray? = withContext(Dispatchers.Default) {
        if (!isModelAvailable) return@withContext fallbackTextEmbedding(text)

        synchronized(interpreterLock) {
            val interp = getOrLoadTextInterpreter()
                ?: return@withContext fallbackTextEmbedding(text)
            val tokens = ClipTokenizer.tokenize(text)
            val input = Array(1) { tokens }
            val output = Array(1) { FloatArray(EmbeddingEntity.DIM) }
            interp.run(input, output)
            VectorMath.normalizeL2(output[0])
        }
    }

    /**
     * Drop cached interpreters and re-resolve the model on next call.
     * Used after [ModelDownloader] finishes a fresh download.
     */
    fun invalidateCaches() {
        synchronized(interpreterLock) {
            runCatching { imageInterpreter?.close() }
            runCatching { textInterpreter?.close() }
            runCatching { gpuDelegate?.close() }
            imageInterpreter = null
            textInterpreter = null
            gpuDelegate = null
            modelAvailable = null
        }
    }

    // ---------- TFLite interpreter lifecycle ----------

    private fun getOrLoadImageInterpreter(): Interpreter? {
        imageInterpreter?.let { return it }
        val buffer = loadModelBuffer(ModelDownloader.IMAGE_MODEL_FILENAME) ?: return null
        val options = Interpreter.Options().apply {
            val compatList = CompatibilityList()
            if (compatList.isDelegateSupportedOnThisDevice) {
                val delegate = GpuDelegate()
                gpuDelegate = delegate
                addDelegate(delegate)
            } else {
                numThreads = 2
            }
        }
        val interp = Interpreter(buffer, options)
        imageInterpreter = interp
        return interp
    }

    private fun getOrLoadTextInterpreter(): Interpreter? {
        textInterpreter?.let { return it }
        val buffer = loadModelBuffer(ModelDownloader.TEXT_MODEL_FILENAME) ?: return null
        val options = Interpreter.Options().apply { numThreads = 2 }
        val interp = Interpreter(buffer, options)
        textInterpreter = interp
        return interp
    }

    /**
     * Resolves a model by filename:
     *   1. Internal storage (downloaded) → memory-mapped for fast startup.
     *   2. APK assets                  → memory-mapped via AssetFileDescriptor.
     *   3. Neither                      → null (caller falls back to hash embedding).
     */
    private fun loadModelBuffer(filename: String): MappedByteBuffer? {
        // 1. Internal storage
        val internalFile = File(context.filesDir, filename)
        if (internalFile.exists() && internalFile.length() > ModelDownloader.MIN_MODEL_BYTES) {
            return mapFile(internalFile)
        }

        // 2. Bundled asset
        return runCatching { mapAsset(filename) }.getOrNull()
    }

    private fun mapFile(file: File): MappedByteBuffer {
        val input = FileInputStream(file)
        return input.channel.map(
            FileChannel.MapMode.READ_ONLY,
            0L,
            file.length()
        ).also { it.order(ByteOrder.LITTLE_ENDIAN) }
    }

    private fun mapAsset(name: String): MappedByteBuffer {
        val fd = context.assets.openFd(name)
        val input = FileInputStream(fd.fileDescriptor)
        return input.channel.map(
            FileChannel.MapMode.READ_ONLY,
            fd.startOffset,
            fd.declaredLength
        ).also { it.order(ByteOrder.LITTLE_ENDIAN) }
    }

    // ---------- Preprocessing ----------

    /** Resizes to 224×224, applies CLIP mean/std, returns a [1, 224, 224, 3] FloatArray (4-D). */
    private fun preprocessBitmap(src: Bitmap): Array<Array<Array<FloatArray>>> {
        val resized = scaleCenterCrop(src, 224, 224)
        val mean = floatArrayOf(0.48145466f, 0.4578275f, 0.40821073f)
        val std = floatArrayOf(0.26862954f, 0.26130258f, 0.27577711f)
        val out = Array(224) { Array(224) { FloatArray(3) } }
        val pixels = IntArray(224 * 224)
        resized.getPixels(pixels, 0, 224, 0, 0, 224, 224)
        var idx = 0
        for (y in 0 until 224) {
            for (x in 0 until 224) {
                val px = pixels[idx++]
                val r = (px shr 16 and 0xFF) / 255f
                val g = (px shr 8 and 0xFF) / 255f
                val b = (px and 0xFF) / 255f
                out[y][x][0] = (r - mean[0]) / std[0]
                out[y][x][1] = (g - mean[1]) / std[1]
                out[y][x][2] = (b - mean[2]) / std[2]
            }
        }
        if (resized !== src) resized.recycle()
        return arrayOf(out)
    }

    private fun scaleCenterCrop(src: Bitmap, outW: Int, outH: Int): Bitmap {
        val inW = src.width
        val inH = src.height
        if (inW == outW && inH == outH) return src

        val scale = maxOf(outW.toFloat() / inW, outH.toFloat() / inH)
        val scaledW = (inW * scale).roundToInt().coerceAtLeast(1)
        val scaledH = (inH * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, scaledW, scaledH, true)
        val startX = ((scaledW - outW) / 2).coerceAtLeast(0)
        val startY = ((scaledH - outH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(scaled, startX, startY, outW, outH)
    }

    // ---------- Fallbacks (used when no TFLite model is available) ----------

    /**
     * Deterministic hash-based fallback so the pipeline stays end-to-end usable
     * while the model is downloading on first run.
     */
    private fun fallbackImageEmbedding(bitmap: Bitmap): FloatArray {
        val small = scaleCenterCrop(bitmap, 32, 32)
        val embedding = FloatArray(EmbeddingEntity.DIM)
        val pixels = IntArray(32 * 32)
        small.getPixels(pixels, 0, 32, 0, 0, 32, 32)
        for ((i, px) in pixels.withIndex()) {
            val r = (px shr 16 and 0xFF) / 255f
            val g = (px shr 8 and 0xFF) / 255f
            val b = (px and 0xFF) / 255f
            val gray = (r + g + b) / 3f
            val bucket = i % 96
            embedding[bucket] += gray
            embedding[96 + (r * 127).toInt()] += 1f / (32 * 32)
            embedding[96 + 128 + (g * 127).toInt()] += 1f / (32 * 32)
            embedding[96 + 256 + (b * 127).toInt()] += 1f / (32 * 32)
        }
        if (small !== bitmap) small.recycle()
        return VectorMath.normalizeL2(embedding)
    }

    private fun fallbackTextEmbedding(text: String): FloatArray {
        val embedding = FloatArray(EmbeddingEntity.DIM)
        val tokens = ClipTokenizer.tokenize(text)
        for (t in tokens) {
            val h = t.toLong() * 2654435761L
            for (i in 0 until EmbeddingEntity.DIM) {
                embedding[i] += ((h xor (i.toLong() * 0x9E3779B9L)) and 0xFF) / 255f - 0.5f
            }
        }
        return VectorMath.normalizeL2(embedding)
    }
}
