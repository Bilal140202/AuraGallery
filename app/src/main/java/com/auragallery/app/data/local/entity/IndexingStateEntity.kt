package com.auragallery.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persistent (singleton) row tracking live progress of the background indexer.
 *
 * Stored in its own table so WorkManager restarts pick up the last-known state
 * without re-scanning MediaStore.
 */
@Entity(tableName = "indexing_state")
data class IndexingStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int = SINGLETON_ID,

    @ColumnInfo(name = "state")
    val state: String,

    @ColumnInfo(name = "processed")
    val processed: Int,

    @ColumnInfo(name = "total")
    val total: Int,

    @ColumnInfo(name = "last_error")
    val lastError: String? = null,

    @ColumnInfo(name = "updated_at_seconds")
    val updatedAtSeconds: Long,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
