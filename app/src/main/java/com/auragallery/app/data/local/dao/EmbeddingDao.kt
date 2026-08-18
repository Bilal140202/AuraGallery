package com.auragallery.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.auragallery.app.data.local.entity.EmbeddingEntity

@Dao
interface EmbeddingDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EmbeddingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<EmbeddingEntity>)

    @Query("SELECT * FROM embeddings WHERE photo_id = :photoId LIMIT 1")
    suspend fun getByPhotoId(photoId: Long): EmbeddingEntity?

    @Query("""
        SELECT e.* FROM embeddings e
        INNER JOIN photos p ON p.id = e.photo_id
        WHERE p.embedding_state = 'Indexed'
          AND p.trashed_at_seconds IS NULL
          AND p.vaulted_at_seconds IS NULL
    """)
    suspend fun getAllForSearch(): List<EmbeddingEntity>

    @Query("SELECT COUNT(*) FROM embeddings")
    suspend fun count(): Int

    @Query("DELETE FROM embeddings WHERE photo_id = :photoId")
    suspend fun delete(photoId: Long)

    @Query("DELETE FROM embeddings")
    suspend fun deleteAll()
}
