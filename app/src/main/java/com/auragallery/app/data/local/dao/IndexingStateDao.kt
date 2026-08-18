package com.auragallery.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.auragallery.app.data.local.entity.IndexingStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IndexingStateDao {

    @Query("SELECT * FROM indexing_state WHERE id = 1 LIMIT 1")
    fun observe(): Flow<IndexingStateEntity?>

    @Query("SELECT * FROM indexing_state WHERE id = 1 LIMIT 1")
    suspend fun get(): IndexingStateEntity?

    @Upsert
    suspend fun upsert(entity: IndexingStateEntity)
}
