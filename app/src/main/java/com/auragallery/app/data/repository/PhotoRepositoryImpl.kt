package com.auragallery.app.data.repository

import android.util.Log
import com.auragallery.app.data.local.AuraGalleryDatabase
import com.auragallery.app.data.local.dao.AlbumDao
import com.auragallery.app.data.local.dao.EmbeddingDao
import com.auragallery.app.data.local.dao.PhotoDao
import com.auragallery.app.data.local.entity.EmbeddingEntity
import com.auragallery.app.data.local.entity.IndexingStateEntity
import com.auragallery.app.data.local.entity.toBlob
import com.auragallery.app.data.local.entity.toDomain
import com.auragallery.app.data.local.entity.toFloatArray
import com.auragallery.app.data.local.entity.toEntity
import com.auragallery.app.data.media.MediaStoreSource
import com.auragallery.app.data.vector.EmbeddingCache
import com.auragallery.app.domain.model.Album
import com.auragallery.app.domain.model.EmbeddingState
import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.repository.PhotoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoRepositoryImpl @Inject constructor(
    private val db: AuraGalleryDatabase,
    private val photoDao: PhotoDao,
    private val embeddingDao: EmbeddingDao,
    private val albumDao: AlbumDao,
    private val mediaStoreSource: MediaStoreSource,
) : PhotoRepository {

    override fun observeGalleryPhotos(): Flow<List<Photo>> =
        photoDao.observeGallery().map { entities -> entities.map { it.toDomain() } }

    override fun observeTrashedPhotos(): Flow<List<Photo>> =
        photoDao.observeTrash().map { it.map { e -> e.toDomain() } }

    override fun observeVaultedPhotos(): Flow<List<Photo>> =
        photoDao.observeVault().map { it.map { e -> e.toDomain() } }

    override fun observeAlbums(): Flow<List<Album>> =
        albumDao.observeAll().map { it.map { e -> e.toDomain() } }

    override suspend fun getIndexedPhotos(): List<Photo> {
        val photos = photoDao.getIndexedPhotos().map { it.toDomain() }
        // Pre-load all embeddings into the in-memory cache so the vector index
        // doesn't have to do per-photo Room round-trips during cosine search.
        EmbeddingCache.clear()
        val embeddings = embeddingDao.getAllForSearch()
        for (e in embeddings) {
            val floatArr = e.vector.toFloatArray(e.dim)
            EmbeddingCache.put(e.photoId, floatArr)
        }
        return photos
    }

    override suspend fun getEmbedding(photoId: Long): FloatArray? {
        val entity = embeddingDao.getByPhotoId(photoId) ?: return null
        return entity.vector.toFloatArray(entity.dim)
    }

    override suspend fun upsert(photos: List<Photo>) {
        photoDao.upsertAll(photos.map { it.toEntity() })
        refreshAlbums()
    }

    override suspend fun upsertEmbedding(photoId: Long, embedding: FloatArray) {
        require(embedding.size == EmbeddingEntity.DIM) {
            "Embedding dim mismatch: expected ${EmbeddingEntity.DIM}, got ${embedding.size}"
        }
        embeddingDao.upsert(
            EmbeddingEntity(
                photoId = photoId,
                vector = embedding.toBlob(),
                dim = embedding.size,
                modelVersion = EmbeddingEntity.MODEL_VERSION,
            )
        )
        photoDao.setEmbeddingState(photoId, EmbeddingState.Indexed.name)
    }

    override suspend fun markTrashed(photoId: Long, trashed: Boolean) {
        val ts = if (trashed) System.currentTimeMillis() / 1000 else null
        photoDao.setTrashed(photoId, ts)
    }

    override suspend fun markVaulted(photoId: Long, vaulted: Boolean) {
        val ts = if (vaulted) System.currentTimeMillis() / 1000 else null
        photoDao.setVaulted(photoId, ts)
    }

    override suspend fun markEmbeddingState(photoId: Long, state: EmbeddingState) {
        photoDao.setEmbeddingState(photoId, state.name)
    }

    override suspend fun deletePermanently(photoId: Long) {
        photoDao.delete(photoId)
        embeddingDao.delete(photoId)
    }

    override suspend fun emptyTrash() = photoDao.emptyTrash()

    override suspend fun forgetPhotosMissingFromMediaStore(knownIds: Set<Long>) {
        if (knownIds.isEmpty()) return
        photoDao.forgetMissing(knownIds.toList())
    }

    override suspend fun count(): Int = photoDao.count()

    private suspend fun refreshAlbums() {
        try {
            val counts = photoDao.getAlbumCounts()
            val albums = counts.mapIndexed { idx, c ->
                val coverPhoto = photoDao.observeGallery().let { /* no-op: just need first */ null }
                com.auragallery.app.data.local.entity.AlbumEntity(
                    id = 0L,
                    bucketId = c.bucket_id,
                    name = c.bucket_name ?: "Folder ${c.bucket_id}",
                    coverUri = "",
                    photoCount = c.cnt,
                    type = Album.Type.Auto.name,
                )
            }
            albumDao.upsertAll(albums)
            albumDao.forgetMissing(counts.map { it.bucket_id })
        } catch (t: Throwable) {
            Log.w("PhotoRepo", "Album refresh skipped: ${t.message}")
        }
    }
}
