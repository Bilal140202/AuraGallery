package com.auragallery.app.service

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.auragallery.app.ai.ClipEngine
import com.auragallery.app.ai.ModelDownloader
import com.auragallery.app.data.local.dao.IndexingStateDao
import com.auragallery.app.data.local.entity.IndexingStateEntity
import com.auragallery.app.domain.model.IndexingStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay

/**
 * One-shot worker that downloads the CLIP TFLite models on first launch.
 *
 * Runs as soon as the user grants photo permission — we don't gate on charging
 * because the download is small (~54 MB total) and the user is actively using
 * the app at this point. We DO gate on battery-not-low to avoid downloading
 * when the user is in low-power mode.
 *
 * On success:
 *   - Invalidates the [ClipEngine]'s interpreter cache so the next call picks
 *     up the freshly-downloaded model files.
 *   - Enqueues [IndexingWorker] to start processing photos immediately.
 *
 * On failure:
 *   - WorkManager will retry with exponential backoff (3 attempts max).
 *   - The ClipEngine will keep using the hash-based fallback so the app stays
 *     usable; subsequent launches will retry the download.
 */
@HiltWorker
class ModelDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val modelDownloader: ModelDownloader,
    private val clipEngine: ClipEngine,
    private val indexingStateDao: IndexingStateDao,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (modelDownloader.isModelAvailable()) {
            Log.i(TAG, "Models already present — skipping download.")
            clipEngine.invalidateCaches()
            IndexingScheduler.triggerOneTime(applicationContext)
            return Result.success()
        }

        return runCatching {
            updateStatus(IndexingStatus.State.Running, 0, 0, "Downloading CLIP models…")
            val ok = modelDownloader.downloadModels { progress ->
                val pct = (progress * 100).toInt()
                Log.i(TAG, "Download progress: $pct%")
                // Persist progress as if it were indexing pre-warm: processed=pct, total=100.
                // The UI shows this as "Preparing on-device AI… $pct%".
                kotlinx.coroutines.runBlocking {
                    indexingStateDao.upsert(
                        IndexingStateEntity(
                            id = IndexingStateEntity.SINGLETON_ID,
                            state = IndexingStatus.State.Running.name,
                            processed = pct,
                            total = 100,
                            lastError = "Downloading CLIP models",
                            updatedAtSeconds = System.currentTimeMillis() / 1000,
                        )
                    )
                }
            }

            if (ok) {
                clipEngine.invalidateCaches()
                IndexingScheduler.triggerOneTime(applicationContext)
                updateStatus(IndexingStatus.State.Idle, 0, 0, null)
                Result.success()
            } else {
                updateStatus(IndexingStatus.State.Failed, 0, 0, "Model download failed")
                Result.retry()
            }
        }.getOrElse { t ->
            Log.e(TAG, "Model download failed", t)
            updateStatus(IndexingStatus.State.Failed, 0, 0, t.message)
            Result.retry()
        }
    }

    private suspend fun updateStatus(state: IndexingStatus.State, processed: Int, total: Int, lastError: String?) {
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
    }

    companion object {
        private const val TAG = "ModelDownloadWorker"
        const val UNIQUE_WORK_NAME = "auragallery.model_download"
    }
}
