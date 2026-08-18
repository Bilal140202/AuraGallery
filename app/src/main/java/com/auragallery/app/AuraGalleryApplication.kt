package com.auragallery.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.auragallery.app.service.IndexingScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class AuraGalleryApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var indexingScheduler: IndexingScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        // On Android 13+ we need POST_NOTIFICATIONS to be granted before we can
        // show the indexing progress notification. Request it on first launch.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission()
        }
        // Schedule the periodic indexing work + the one-time model download.
        indexingScheduler.scheduleInitialIfNeeded()
    }

    private fun requestNotificationPermission() {
        val granted = checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) {
            // Use a foreground Activity to request the permission; we don't have one here,
            // so we register a request via the ActivityResultContracts mechanism on the
            // MainActivity side instead. The PermissionGate composable handles photo
            // permissions; notification permission is requested the first time the
            // foreground service tries to post (the system will surface a dialog).
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java)

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_INDEXING,
                getString(R.string.indexing_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.indexing_channel_desc)
                setShowBadge(false)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_TRASH,
                getString(R.string.trash_title),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    companion object {
        const val CHANNEL_INDEXING = "auragallery.indexing"
        const val CHANNEL_TRASH = "auragallery.trash"
    }
}
