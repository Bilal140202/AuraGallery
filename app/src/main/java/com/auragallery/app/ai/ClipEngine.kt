package com.auragallery.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import com.auragallery.app.data.local.entity.EmbeddingEntity
import java.io.FileInputStream
import java.nio.ByteBuffer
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
 *   - **image_encoder.tflite**: 224×224 RGB bitmap → 512-dim image embedding.
 *   - **text_encoder.tflite**: 77-token int32 input → 512-dim text embedding.
 *
 * Both heads share the same 512-dim output space so that dot(image, text)
 * ≈ cosine similarity between a photo and a natural-language description.
 *
 * The model files are loaded lazily on first use. If the assets are absent
 * (which happens during the very first cold start before the user grants
 * permission, or during a CI build), [encodeImage] and [encodeText] fall
 * back to a deterministic pseudo-embedding so the rest of the pipeline
 * (Room, vector search, UI) can still be exercised end-to-end.
 *
 * All public functions are safe to call from the main thread — they internally
 * switch to Dispatchers.Default. The TFLite Interpreter itself is NOT thread-safe,
 * so every call is serialized through a synchronized block on [interpreterLock].
 */
@Singleton
class ClipEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val interpreterLock = Any()

    @Volatile private var imageInterpreter: Interpreter? = null
    @Volatile private var textInterpreter: Interpreter? = null
    @Volatile private var gpuDelegate: GpuDelegate? = null
    @Volatile private var modelAvailable: Boolean? = null

    val isModelAvailable: Boolean
        get() {
            modelAvailable?.let { return it }
            val available = runCatching {
                context.assets.openFd(IMAGE_MODEL_ASSET).use { it.length > 0 } &&
                    context.assets.openFd(TEXT_MODEL_ASSET).use { it.length > 0 }
            }.getOrDefault(false)
            modelAvailable = available
            return available
        }

    /** Encode a Bitmap into a pre-normalised 512-dim image embedding. */
    suspend fun encodeImage(bitmap: Bitmap): FloatArray = withContext(Dispatchers.Default) {
        if (!isModelAvailable) return@withContext fallbackImageEmbedding(bitmap)

        synchronized(interpreterLock) {
            val interp = getOrLoadImageInterpreter()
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
            val interp = getOrLoadTextInterpreter() ?: return@withContext null
            val tokens = ClipTokenizer.tokenize(text)
            val input = Array(1) { tokens }
            val output = Array(1) { FloatArray(EmbeddingEntity.DIM) }
            interp.run(input, output)
            VectorMath.normalizeL2(output[0])
        }
    }

    // ---------- TFLite interpreter lifecycle ----------

    private fun getOrLoadImageInterpreter(): Interpreter {
        imageInterpreter?.let { return it }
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
        val interp = Interpreter(loadMappedAsset(IMAGE_MODEL_ASSET), options)
        imageInterpreter = interp
        return interp
    }

    private fun getOrLoadTextInterpreter(): Interpreter? {
        textInterpreter?.let { return it }
        return runCatching {
            val options = Interpreter.Options().apply { numThreads = 2 }
            val interp = Interpreter(loadMappedAsset(TEXT_MODEL_ASSET), options)
            textInterpreter = interp
            interp
        }.getOrNull()
    }

    private fun loadMappedAsset(name: String): MappedByteBuffer {
        val fd = context.assets.openFd(name)
        val input = FileInputStream(fd.fileDescriptor)
        val mapped = input.channel.map(
            FileChannel.MapMode.READ_ONLY,
            fd.startOffset,
            fd.declaredLength
        )
        mapped.order(ByteOrder.LITTLE_ENDIAN)
        return mapped
    }

    // ---------- Preprocessing ----------

    /** Resizes to 224×224, applies CLIP mean/std, returns a [1, 224, 224, 3] FloatArray (4-D). */
    private fun preprocessBitmap(src: Bitmap): Array<Array<Array<FloatArray>>> {
        val resized = scaleCenterCrop(src, 224, 224)
        // CLIP normalisation constants.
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

    // ---------- Fallbacks (used when the TFLite model is not bundled) ----------

    /** Deterministic hash-based fallback so the pipeline stays end-to-end usable without the model files. */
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

    companion object {
        const val IMAGE_MODEL_ASSET = "clip_image_encoder.tflite"
        const val TEXT_MODEL_ASSET = "clip_text_encoder.tflite"
    }
}
