package com.auragallery.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores the CLIP image embedding for a single photo as a packed blob.
 *
 * We deliberately store embeddings in their own table (not as a column on `photos`)
 * so that:
 *   1. The gallery grid query can scan `photos` without dragging 512-float blobs along.
 *   2. We can rebuild embeddings (reindex) without touching the photo metadata.
 *   3. Vector search can perform a full-table scan over a small, contiguous table.
 *
 * Embedding format: Float32 little-endian, dimension = [EmbeddingEntity.DIM].
 */
@Entity(tableName = "embeddings")
data class EmbeddingEntity(
    @PrimaryKey
    @ColumnInfo(name = "photo_id")
    val photoId: Long,

    @ColumnInfo(name = "vector")
    val vector: ByteArray,

    @ColumnInfo(name = "dim")
    val dim: Int,

    @ColumnInfo(name = "model_version")
    val modelVersion: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EmbeddingEntity) return false
        return photoId == other.photoId &&
            dim == other.dim &&
            modelVersion == other.modelVersion &&
            vector.contentEquals(other.vector)
    }

    override fun hashCode(): Int {
        var result = photoId.hashCode()
        result = 31 * result + vector.contentHashCode()
        result = 31 * result + dim
        result = 31 * result + modelVersion
        return result
    }

    companion object {
        const val DIM = 512
        const val MODEL_VERSION = 1
    }
}
