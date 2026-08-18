package com.auragallery.app.data.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.model.EmbeddingState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads the user's local photo library from the Android MediaStore.
 *
 * All access happens off the main thread. We project only the columns we need
 * to keep memory pressure low when scrolling 5000+ photos.
 *
 * The MediaStore is the only place we read photos from — there is no cloud sync,
 * and no network code anywhere in this class. This is what makes the app "local-first".
 */
@Singleton
class MediaStoreSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun loadAllPhotos(includeVideos: Boolean = true): List<Photo> = withContext(Dispatchers.IO) {
        val resolver: ContentResolver = context.contentResolver

        val collection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val projection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_TAKEN,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                MediaStore.Images.Media.MIME_TYPE,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Images.Media.BUCKET_ID,
                MediaStore.Images.Media.RELATIVE_PATH,
            )
        } else {
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_TAKEN,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                MediaStore.Images.Media.MIME_TYPE,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Images.Media.BUCKET_ID,
                MediaStore.Images.Media.DATA,
            )
        }

        val result = ArrayList<Photo>(512)
        resolver.query(collection, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateTakenIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val dateAddedIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val widthIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val bucketNameIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val bucketIdIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                val mime = cursor.getString(mimeIdx) ?: "image/jpeg"
                val isVideo = mime.startsWith("video/")
                if (isVideo && !includeVideos) continue

                val dateTakenMillis = cursor.getLong(dateTakenIdx)
                // Some manufacturers write 0 for DATE_TAKEN; fall back to DATE_ADDED (which is seconds).
                val dateTakenSeconds = if (dateTakenMillis > 0) dateTakenMillis / 1000 else cursor.getLong(dateAddedIdx)

                val contentUri = ContentUris.withAppendedId(
                    if (isVideo) {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q)
                            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                        else
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    } else {
                        collection
                    },
                    id
                )

                result.add(
                    Photo(
                        id = id,
                        uri = contentUri,
                        displayName = cursor.getString(nameIdx) ?: "image-$id",
                        dateTakenSeconds = dateTakenSeconds,
                        dateAddedSeconds = cursor.getLong(dateAddedIdx),
                        sizeBytes = cursor.getLong(sizeIdx),
                        width = cursor.getInt(widthIdx).coerceAtLeast(1),
                        height = cursor.getInt(heightIdx).coerceAtLeast(1),
                        mimeType = mime,
                        isVideo = isVideo,
                        bucketName = cursor.getString(bucketNameIdx) ?: "Unknown",
                        bucketId = cursor.getLong(bucketIdIdx),
                        embeddingState = EmbeddingState.Pending,
                    )
                )
            }
        }
        result
    }

    suspend fun loadVideos(): List<Photo> = withContext(Dispatchers.IO) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return@withContext emptyList()
        val resolver = context.contentResolver
        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.DURATION,
        )

        val result = ArrayList<Photo>(64)
        resolver.query(collection, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val dateTakenIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_TAKEN)
            val dateAddedIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val widthIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val bucketNameIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val bucketIdIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
            val durationIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                val contentUri = ContentUris.withAppendedId(collection, id)
                val dateTakenMillis = cursor.getLong(dateTakenIdx)
                result.add(
                    Photo(
                        id = id,
                        uri = contentUri,
                        displayName = cursor.getString(nameIdx) ?: "video-$id",
                        dateTakenSeconds = if (dateTakenMillis > 0) dateTakenMillis / 1000 else cursor.getLong(dateAddedIdx),
                        dateAddedSeconds = cursor.getLong(dateAddedIdx),
                        sizeBytes = cursor.getLong(sizeIdx),
                        width = cursor.getInt(widthIdx).coerceAtLeast(1),
                        height = cursor.getInt(heightIdx).coerceAtLeast(1),
                        mimeType = cursor.getString(mimeIdx) ?: "video/mp4",
                        isVideo = true,
                        bucketName = cursor.getString(bucketNameIdx) ?: "Unknown",
                        bucketId = cursor.getLong(bucketIdIdx),
                        embeddingState = EmbeddingState.Pending,
                        durationMillis = cursor.getLong(durationIdx).takeIf { it > 0 },
                    )
                )
            }
        }
        result
    }
}
