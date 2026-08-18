package com.auragallery.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One row per photo on the user's device.
 *
 * Indexed columns are the ones the gallery grid actually filters/sort on.
 * `embedding_state` drives the indexer state machine.
 */
@Entity(
    tableName = "photos",
    indices = [
        Index("date_taken_seconds"),
        Index("bucket_id"),
        Index("embedding_state"),
        Index("is_video"),
    ]
)
data class PhotoEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Long,

    @ColumnInfo(name = "uri")
    val uri: String,

    @ColumnInfo(name = "display_name")
    val displayName: String,

    @ColumnInfo(name = "date_taken_seconds")
    val dateTakenSeconds: Long,

    @ColumnInfo(name = "date_added_seconds")
    val dateAddedSeconds: Long,

    @ColumnInfo(name = "size_bytes")
    val sizeBytes: Long,

    @ColumnInfo(name = "width")
    val width: Int,

    @ColumnInfo(name = "height")
    val height: Int,

    @ColumnInfo(name = "mime_type")
    val mimeType: String,

    @ColumnInfo(name = "is_video")
    val isVideo: Boolean,

    @ColumnInfo(name = "bucket_name")
    val bucketName: String,

    @ColumnInfo(name = "bucket_id")
    val bucketId: Long,

    @ColumnInfo(name = "duration_millis")
    val durationMillis: Long? = null,

    @ColumnInfo(name = "embedding_state")
    val embeddingState: String,

    @ColumnInfo(name = "trashed_at_seconds")
    val trashedAtSeconds: Long? = null,

    @ColumnInfo(name = "vaulted_at_seconds")
    val vaultedAtSeconds: Long? = null,
)
