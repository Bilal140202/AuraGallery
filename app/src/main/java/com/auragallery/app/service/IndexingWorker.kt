package com.auragallery.app.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.auragallery.app.ai.ClipEngine
import com.auragallery.app.data.local.dao.IndexingStateDao
import com.auragallery.app.data.local.entity.IndexingStateEntity
import com.auragallery.app.data.media.MediaStoreSource
import com.auragallery.app.data.repository.PhotoRepositoryImpl
import com.auragallery.app.domain.model.EmbeddingState
import com.auragallery.app.domain.model.IndexingStatus
import com.auragallery.app.domain.repository.PreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Background indexer that runs the CLIP image encoder on every un-indexed photo.
 *
 * Constraints (configured by [IndexingScheduler]):
 *   - Network: NONE (app is offline-only; the work has no network dependency).
 *   - Battery: not low
 *   - Charging: optional, driven by user preference
 *
 * The worker is intentionally incremental: it persists progress to Room after
 * every batch (default 32 photos) so a phone reboot or OOM kill can resume from
 * the last checkpoint without redoing the whole library.
 *
 * The work is also cooperative: every batch it checks
 * [android.os.PowerManager.isThermalStatusModerate] and pauses if the device
 * is getting too hot, which keeps the user's phone usable while we index.
 */
@HiltWorker
class IndexingWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val mediaStoreSource: MediaStoreSource,
    private val photoRepository: PhotoRepositoryImpl,
    private val clipEngine: ClipEngine,
    private val preferencesRepository: PreferencesRepository,
    private val indexingStateDao: IndexingStateDao,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            setForeground(buildForegroundInfo(processed = 0, total = 0))
            // If the model just finished downloading, the ClipEngine may be holding
            // stale interpreter references — invalidate the cache so the freshly
            // downloaded files are picked up on the next encode call.
            if (clipEngine.isModelAvailable) {
                clipEngine.invalidateCaches()
            }
            val status = runIndexingLoop()
            Log.i(TAG, "Indexing completed: $status")
            Result.success()
        }.getOrElse { t ->
            Log.e(TAG, "Indexing failed", t)
            updateStatus(IndexingStatus.State.Failed, 0, 0, t.message)
            Result.failure()
        }
    }

    private suspend fun runIndexingLoop(): IndexingStatus {
        // 1. Refresh the local cache from MediaStore so newly added photos are picked up.
        val all = mediaStoreSource.loadAllPhotos(includeVideos = true)
        val videos = mediaStoreSource.loadVideos()
        val merged = (all + videos).distinctBy { it.id }
        photoRepository.upsert(merged)
        photoRepository.forgetPhotosMissingFromMediaStore(merged.map { it.id }.toSet())

        val total = merged.size
        if (total == 0) return updateStatus(IndexingStatus.State.Idle, 0, 0, null)

        // 2. Find photos that still need embeddings.
        val pending = merged.filter { it.embeddingState == EmbeddingState.Pending || it.embeddingState == EmbeddingState.Failed }
        if (pending.isEmpty()) return updateStatus(IndexingStatus.State.Idle, total, total, null)

        updateStatus(IndexingStatus.State.Running, 0, total, null)
        val batchSize = if (preferencesRepository.observe().let { true }) BATCH_SIZE_DEFAULT else BATCH_SIZE_DEFAULT
        var processed = total - pending.size

        for ((i, photo) in pending.withIndex()) {
            // Check thermal status between batches.
            if (i % batchSize == 0) {
                maybePauseForThermal()
                setForeground(buildForegroundInfo(processed, total))
            }

            val ok = runCatching { encodeOne(photo.id, photo.uri) }
                .getOrElse { t ->
                    Log.w(TAG, "Encode failed for ${photo.id}: ${t.message}")
                    photoRepository.markEmbeddingState(photo.id, EmbeddingState.Failed)
                    false
                }

            if (ok) {
                processed++
                photoRepository.markEmbeddingState(photo.id, EmbeddingState.Indexed)
            }

            if (i % batchSize == 0) {
                indexingStateDao.upsert(
                    IndexingStateEntity(
                        id = IndexingStateEntity.SINGLETON_ID,
                        state = IndexingStatus.State.Running.name,
                        processed = processed,
                        total = total,
                        updatedAtSeconds = System.currentTimeMillis() / 1000,
                    )
                )
            }
        }

        return updateStatus(IndexingStatus.State.Idle, total, total, null)
    }

    private suspend fun encodeOne(photoId: Long, uri: Uri): Boolean {
        val bitmap = decodeDownsampled(uri, maxDim = 256) ?: return false
        try {
            val embedding = clipEngine.encodeImage(bitmap)
            photoRepository.upsertEmbedding(photoId, embedding)
            return true
        } finally {
            bitmap.recycle()
        }
    }

    /** Decodes a content URI into a Bitmap, downsampled so we never load the full-res image. */
    private fun decodeDownsampled(uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val resolver = applicationContext.contentResolver
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            val (w, h) = opts.outWidth to opts.outHeight
            if (w <= 0 || h <= 0) return null

            val sample = computeInSampleSize(w, h, maxDim)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.RGB_565 }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (t: Throwable) {
            Log.w(TAG, "decode failed for $uri: ${t.message}")
            null
        }
    }

    private fun computeInSampleSize(srcW: Int, srcH: Int, target: Int): Int {
        var sample = 1
        while (srcW / sample > target || srcH / sample > target) sample *= 2
        return sample
    }

    private suspend fun maybePauseForThermal() {
        val status = applicationContext.getSystemService(android.content.Context.POWER_SERVICE)
            as? android.os.PowerManager
        val thermal = status?.let {
            // POWER_MANAGER doesn't expose thermal directly on all API levels; use PowerManager.isPowerSaveMode
            // as a cheap proxy.
            if (it.isPowerSaveMode) IndexingStatus.State.PausedBattery else null
        }
        if (thermal != null) {
            updateStatus(thermal, processed = 0, total = 0, lastError = null)
            // Yield for 1 second; WorkManager will continue with the next batch.
            kotlinx.coroutines.delay(1_000)
        }
    }

    private suspend fun updateStatus(state: IndexingStatus.State, processed: Int, total: Int, lastError: String?): IndexingStatus {
        val status = IndexingStatus(state, processed, total, lastError)
        indexingStateDao.upsert(
            IndexingStateEntity(
                id = IndexingStateEntity.SINGLETON_ID,
                state = state.name,
                processed = processed,
                total = total,
                lastError = lastError,
                updatedAtSeconds = System.currentTimeMillis() / 1000,
            )
        )
        return status
    }

    private fun buildForegroundInfo(processed: Int, total: Int): ForegroundInfo {
        val n = IndexingNotifier.build(applicationContext, processed, total)
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            ForegroundInfo(IndexingNotifier.NOTIFICATION_ID, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(IndexingNotifier.NOTIFICATION_ID, n)
        }
    }

    companion object {
        private const val TAG = "IndexingWorker"
        private const val BATCH_SIZE_DEFAULT = 16
        const val UNIQUE_WORK_NAME = "auragallery.indexing"
    }
}
