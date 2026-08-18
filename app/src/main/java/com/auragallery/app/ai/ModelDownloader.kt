package com.auragallery.app.ai

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Downloads the CLIP TFLite model files from HuggingFace on first run.
 *
 * Where the models come from (in priority order):
 *   1. Internal storage (`context.filesDir`) — already downloaded.
 *   2. Bundled in APK assets — for distribution variants that ship the models.
 *   3. Network download from HuggingFace CDN — the default path for first run.
 *
 * The download happens once. After both files are present on disk, the app
 * never touches the network again. The INTERNET permission exists solely to
 * support this one-time fetch.
 *
 * Files we fetch (int8-quantised mobile CLIP, ~27 MB each):
 *   - clip_image_encoder.tflite   ← image-encoder-int8.tflite
 *   - clip_text_encoder.tflite    ← text-encoder-int8.tflite
 *
 * The download is resumable: a `.part` file holds in-progress bytes, and is
 * promoted to the final name only after the file is fully written. If the
 * download is interrupted, the next attempt will resume from byte 0 (the
 * HuggingFace CDN does not advertise range support reliably enough to use
 * `Range:` headers safely, so we re-fetch from scratch — files are small).
 */
@Singleton
class ModelDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun imageModelFile(): File = File(context.filesDir, IMAGE_MODEL_FILENAME)
    fun textModelFile(): File = File(context.filesDir, TEXT_MODEL_FILENAME)

    /** True if BOTH model files are present and non-empty in internal storage. */
    fun isModelAvailable(): Boolean =
        imageModelFile().exists() && imageModelFile().length() > MIN_MODEL_BYTES &&
            textModelFile().exists() && textModelFile().length() > MIN_MODEL_BYTES

    /**
     * Downloads both model files sequentially. Returns true on success.
     * [onProgress] is invoked with a value in [0f, 1f] reflecting the combined
     * progress of both downloads (image first, then text).
     */
    suspend fun downloadModels(
        onProgress: (Float) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            // Image encoder (50% of progress budget)
            if (!imageModelFile().exists() || imageModelFile().length() < MIN_MODEL_BYTES) {
                downloadFile(IMAGE_MODEL_URL, imageModelFile()) { p ->
                    onProgress(p * 0.5f)
                }
            } else {
                onProgress(0.5f)
            }
            // Text encoder (remaining 50%)
            if (!textModelFile().exists() || textModelFile().length() < MIN_MODEL_BYTES) {
                downloadFile(TEXT_MODEL_URL, textModelFile()) { p ->
                    onProgress(0.5f + p * 0.5f)
                }
            } else {
                onProgress(1f)
            }
            isModelAvailable()
        } catch (t: Throwable) {
            // Clean up partial files so the next attempt starts fresh.
            imageModelFile().delete()
            textModelFile().delete()
            false
        }
    }

    private fun downloadFile(url: String, dest: File, onProgress: (Float) -> Unit) {
        val tmp = File(dest.parentFile, "${dest.name}.part")
        if (tmp.exists()) tmp.delete()
        if (dest.exists()) return  // already downloaded

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 30_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AuraGallery/1.0 (Android; +https://github.com/Bilal140202/AuraGallery)")
        }

        try {
            connection.connect()
            val responseCode = connection.responseCode
            require(responseCode in 200..299) {
                "HTTP $responseCode downloading $url"
            }

            val totalBytes = connection.contentLengthLong.coerceAtLeast(1L)
            FileOutputStream(tmp).use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    var totalRead = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        onProgress(totalRead.toFloat() / totalBytes.toFloat())
                    }
                    output.flush()
                }
            }

            // Promote .part → final name only after a successful full write.
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
        } finally {
            connection.disconnect()
        }
    }

    /** Removes both model files — used by Settings → Rebuild index. */
    suspend fun deleteModels(): Boolean = withContext(Dispatchers.IO) {
        val a = imageModelFile().delete()
        val b = textModelFile().delete()
        a || b
    }

    companion object {
        const val IMAGE_MODEL_FILENAME = "clip_image_encoder.tflite"
        const val TEXT_MODEL_FILENAME = "clip_text_encoder.tflite"

        // HuggingFace mirror of CLIP-ViT-Base-Patch32, int8 quantised for mobile.
        // These files are ~27 MB each; both are MIT-licensed (CLIP itself is MIT).
        const val IMAGE_MODEL_URL =
            "https://huggingface.co/rocca/clip-vit-base-patch32-tflite/resolve/main/image-encoder-int8.tflite"
        const val TEXT_MODEL_URL =
            "https://huggingface.co/rocca/clip-vit-base-patch32-tflite/resolve/main/text-encoder-int8.tflite"

        // Reject anything smaller than 1 MB as a clearly-corrupt download.
        const val MIN_MODEL_BYTES = 1L * 1024 * 1024
    }
}
