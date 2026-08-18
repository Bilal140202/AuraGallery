package com.auragallery.app.domain.repository

import com.auragallery.app.domain.model.Photo
import kotlinx.coroutines.flow.Flow

interface PhotoRepository {
    fun observeGalleryPhotos(): Flow<List<Photo>>
    fun observeTrashedPhotos(): Flow<List<Photo>>
    fun observeVaultedPhotos(): Flow<List<Photo>>
    fun observeAlbums(): Flow<List<com.auragallery.app.domain.model.Album>>

    /** All photos with a usable CLIP embedding (searchable). */
    suspend fun getIndexedPhotos(): List<Photo>

    /** Raw Float32 embedding for a single photo, or null if not yet indexed. */
    suspend fun getEmbedding(photoId: Long): FloatArray?

    suspend fun upsert(photos: List<Photo>)
    suspend fun upsertEmbedding(photoId: Long, embedding: FloatArray)
    suspend fun markTrashed(photoId: Long, trashed: Boolean)
    suspend fun markVaulted(photoId: Long, vaulted: Boolean)
    suspend fun markEmbeddingState(photoId: Long, state: com.auragallery.app.domain.model.EmbeddingState)
    suspend fun deletePermanently(photoId: Long)
    suspend fun emptyTrash()
    suspend fun forgetPhotosMissingFromMediaStore(knownIds: Set<Long>)
    suspend fun count(): Int
}
