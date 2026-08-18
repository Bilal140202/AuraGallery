package com.auragallery.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A user-created or auto-derived album (folder) plus its cached cover uri.
 */
@Entity(
    tableName = "albums",
    indices = [Index("bucket_id", unique = true)]
)
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "bucket_id")
    val bucketId: Long,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "cover_uri")
    val coverUri: String,

    @ColumnInfo(name = "photo_count")
    val photoCount: Int,

    @ColumnInfo(name = "type")
    val type: String,
)
