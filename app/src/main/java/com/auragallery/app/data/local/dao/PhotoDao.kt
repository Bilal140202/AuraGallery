package com.auragallery.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.auragallery.app.data.local.entity.PhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {

    @Query("""
        SELECT * FROM photos
        WHERE trashed_at_seconds IS NULL
          AND vaulted_at_seconds IS NULL
        ORDER BY date_taken_seconds DESC
    """)
    fun observeGallery(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE trashed_at_seconds IS NOT NULL ORDER BY trashed_at_seconds DESC")
    fun observeTrash(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE vaulted_at_seconds IS NOT NULL ORDER BY vaulted_at_seconds DESC")
    fun observeVault(): Flow<List<PhotoEntity>>

    @Query("""
        SELECT * FROM photos
        WHERE embedding_state = 'Indexed'
          AND trashed_at_seconds IS NULL
          AND vaulted_at_seconds IS NULL
        ORDER BY date_taken_seconds DESC
    """)
    suspend fun getIndexedPhotos(): List<PhotoEntity>

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM photos WHERE embedding_state = 'Indexed'")
    suspend fun countIndexed(): Int

    @Query("SELECT * FROM photos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PhotoEntity?

    @Upsert
    suspend fun upsertAll(photos: List<PhotoEntity>)

    @Query("UPDATE photos SET trashed_at_seconds = :trashedAtSeconds WHERE id = :id")
    suspend fun setTrashed(id: Long, trashedAtSeconds: Long?)

    @Query("UPDATE photos SET vaulted_at_seconds = :vaultedAtSeconds WHERE id = :id")
    suspend fun setVaulted(id: Long, vaultedAtSeconds: Long?)

    @Query("UPDATE photos SET embedding_state = :state WHERE id = :id")
    suspend fun setEmbeddingState(id: Long, state: String)

    @Query("DELETE FROM photos WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM photos WHERE trashed_at_seconds IS NOT NULL")
    suspend fun emptyTrash()

    @Query("DELETE FROM photos WHERE id NOT IN (:aliveIds)")
    suspend fun forgetMissing(aliveIds: List<Long>)

    @Query("SELECT bucket_id, bucket_name, COUNT(*) as cnt FROM photos WHERE trashed_at_seconds IS NULL GROUP BY bucket_id, bucket_name")
    suspend fun getAlbumCounts(): List<BucketCount>
}

data class BucketCount(
    val bucket_id: Long,
    val bucket_name: String,
    val cnt: Int,
)
