package com.auragallery.app.domain.usecase

import com.auragallery.app.ai.ClipEngine
import com.auragallery.app.domain.model.SearchHit
import com.auragallery.app.domain.model.SearchResult
import com.auragallery.app.domain.repository.PhotoRepository
import com.auragallery.app.domain.repository.SearchRepository
import javax.inject.Inject

/**
 * Encodes a user-supplied natural-language query into a CLIP text embedding,
 * then finds the most similar indexed photos via a local cosine-similarity scan.
 *
 * All work is on-device and synchronous-from-caller perspective (suspending).
 */
class SearchPhotosUseCase @Inject constructor(
    private val clipEngine: ClipEngine,
    private val photoRepository: PhotoRepository,
    private val searchRepository: SearchRepository,
) {

    suspend operator fun invoke(rawQuery: String, limit: Int = 60): SearchResult {
        val query = rawQuery.trim()
        if (query.isEmpty()) return SearchResult(query, emptyList(), 0L, 0)

        val started = System.currentTimeMillis()
        val textEmbedding = clipEngine.encodeText(query)
            ?: return SearchResult(query, emptyList(), 0L, 0)

        val indexed = photoRepository.getIndexedPhotos()
        if (indexed.isEmpty()) {
            return SearchResult(query, emptyList(), System.currentTimeMillis() - started, 0)
        }

        val hits = searchRepository.cosineSearch(
            queryEmbedding = textEmbedding,
            candidates = indexed,
            limit = limit
        )

        return SearchResult(
            query = query,
            results = hits.mapIndexed { idx, (photo, score) ->
                SearchHit(photo = photo, score = score, rank = idx)
            },
            durationMillis = System.currentTimeMillis() - started,
            totalIndexed = indexed.size,
        )
    }

    /**
     * Find photos visually similar to a given photo — used by the viewer's "Find similar"
     * action. Re-encodes nothing: reuses the stored image embedding.
     */
    suspend fun similarTo(photoId: Long, limit: Int = 30): List<SearchHit> {
        val reference = photoRepository.getEmbedding(photoId) ?: return emptyList()
        val indexed = photoRepository.getIndexedPhotos().filterNot { it.id == photoId }
        val hits = searchRepository.cosineSearch(
            queryEmbedding = reference,
            candidates = indexed,
            limit = limit
        )
        return hits.mapIndexed { idx, (photo, score) ->
            SearchHit(photo = photo, score = score, rank = idx)
        }
    }
}
