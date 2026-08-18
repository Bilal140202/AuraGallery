package com.auragallery.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.auragallery.app.MainActivity
import com.auragallery.app.R
import com.auragallery.app.AuraGalleryApplication

/**
 * Builds the silent foreground notification shown while [IndexingWorker] is running.
 *
 * Importance is LOW so it doesn't make a sound; it just lives in the shade
 * with a determinate progress bar.
 */
object IndexingNotifier {

    const val NOTIFICATION_ID = 4201

    fun build(context: Context, processed: Int, total: Int): Notification {
        val pm = context.getSystemService(NotificationManager::class.java)
        // Ensure channel exists (also created in AuraGalleryApplication, but be defensive).
        if (pm.getNotificationChannel(AuraGalleryApplication.CHANNEL_INDEXING) == null) {
            pm.createNotificationChannel(
                android.app.NotificationChannel(
                    AuraGalleryApplication.CHANNEL_INDEXING,
                    context.getString(R.string.indexing_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.indexing_channel_desc)
                    setShowBadge(false)
                }
            )
        }

        val progressMax = total.coerceAtLeast(1)
        val progressCurrent = processed.coerceIn(0, progressMax)
        val isIndeterminate = total == 0

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = context.getString(R.string.indexing_title)
        val text = when {
            total == 0 -> context.getString(R.string.indexing_body_initial)
            processed == total -> context.getString(R.string.indexing_body_done)
            else -> context.getString(R.string.indexing_body_running, processed, total)
        }

        return NotificationCompat.Builder(context, AuraGalleryApplication.CHANNEL_INDEXING)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_aura_logo)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(contentIntent)
            .setProgress(progressMax, progressCurrent, isIndeterminate)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
