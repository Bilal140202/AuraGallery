package com.auragallery.app.service

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.auragallery.app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules the [IndexingWorker] via WorkManager.
 *
 * We use TWO work requests:
 *   - A one-time request enqueued immediately on first launch (or whenever
 *     the user manually triggers "rebuild index" from settings).
 *   - A periodic daily request that picks up newly-added photos overnight.
 *
 * The constraints are tuned for battery friendliness:
 *   - NetworkType: NOT_REQUIRED (we never use the network).
 *   - Battery: not low.
 *   - Charging: optional, controlled by user preference.
 *
 * We deliberately do NOT set requiresStorageNotLow(false) — indexing
 * can be paused by the OS when storage is critically low; this is fine.
 */
@Singleton
class IndexingScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepository,
) {

    /** Called once at app startup. Enqueues the daily periodic worker if not yet present. */
    fun scheduleInitialIfNeeded() {
        val wm = WorkManager.getInstance(context)

        // Always enqueue the periodic daily sync; replace if it already exists.
        val periodic = PeriodicWorkRequestBuilder<IndexingWorker>(
            24, TimeUnit.HOURS,
            6, TimeUnit.HOURS
        )
            .setConstraints(staticConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG_PERIODIC)
            .build()

        wm.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )

        // Also kick off the one-time model download on first launch.
        scheduleModelDownload()
    }

    /** Enqueue a one-shot immediate indexing run. Used by Settings → Rebuild index. */
    suspend fun scheduleOneTime(force: Boolean = false) {
        val wm = WorkManager.getInstance(context)
        val request = OneTimeWorkRequestBuilder<IndexingWorker>()
            .setConstraints(dynamicConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG_ONESHOT)
            .build()
        wm.enqueueUniqueWork(
            UNIQUE_ONESHOT,
            if (force) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Enqueue the one-time CLIP model download on first launch.
     * Idempotent: if the work already exists, KEEP is used so we don't restart the download.
     */
    fun scheduleModelDownload() {
        val wm = WorkManager.getInstance(context)
        val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG_MODEL_DOWNLOAD)
            .build()
        wm.enqueueUniqueWork(
            ModelDownloadWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Constraints used for the periodic work. We avoid reading prefs here so this is
     * callable synchronously at app startup. The user can change charging preference
     * in Settings, which will trigger a re-enqueue via [scheduleOneTime].
     */
    private fun staticConstraints(): Constraints {
        return Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .setRequiresBatteryNotLow(true)
            .build()
    }

    /** Constraints for the one-shot work, honouring the user's charging preference. */
    private suspend fun dynamicConstraints(): Constraints {
        val prefs = preferencesRepository.observe().first()
        val builder = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .setRequiresBatteryNotLow(true)
        if (prefs.onlyIndexWhenCharging) builder.setRequiresCharging(true)
        return builder.build()
    }

    companion object {
        const val UNIQUE_PERIODIC = "auragallery.indexing.periodic"
        const val UNIQUE_ONESHOT = "auragallery.indexing.oneshot"
        const val TAG_PERIODIC = "auragallery.indexing.periodic.tag"
        const val TAG_ONESHOT = "auragallery.indexing.oneshot.tag"
        const val TAG_MODEL_DOWNLOAD = "auragallery.model_download.tag"

        /**
         * Trigger a one-shot indexing run from any context (used by [ModelDownloadWorker]
         * after the models finish downloading). Static so workers don't need to inject the
         * scheduler.
         */
        fun triggerOneTime(context: Context) {
            val wm = WorkManager.getInstance(context)
            val request = OneTimeWorkRequestBuilder<IndexingWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                        .setRequiresBatteryNotLow(true)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .addTag(TAG_ONESHOT)
                .build()
            wm.enqueueUniqueWork(UNIQUE_ONESHOT, ExistingWorkPolicy.KEEP, request)
        }
    }
}
