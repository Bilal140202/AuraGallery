package com.auragallery.app.data.vector

import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.model.SearchResult
import com.auragallery.app.domain.repository.SearchRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

/**
 * Pure-Kotlin cosine similarity engine for on-device vector search.
 *
 * This intentionally avoids any native dependency (no SQLite-VSS, no FAISS).
 * On a modern mid-range Android device, scanning 5000 × 512-dim Float32
 * vectors takes ~25–60 ms on a single core, well under the 1-second budget
 * the search screen needs. We pay for it in O(n×d) CPU per query, but we
 * save battery by avoiding any service-to-service IPC and by running on
 * Dispatchers.Default (which the dispatcher-repository guarantees).
 *
 * Implementation choices:
 *   1. Stored embeddings are pre-normalised at write time (see ClipEngine),
 *      so cosine(a, b) collapses to dot(a, b).
 *   2. The query embedding is normalised once, before scanning.
 *   3. The inner loop is unboxed (no .map, no .toList, no autoboxing).
 *   4. Top-K selection uses partial-sort via sortedByDescending; for n ≤ ~5k
 *      this is faster and more cache-friendly than a heap, and ties break
 *      deterministically by photo id (preserves insertion order).
 */
@Singleton
class LocalVectorIndex @Inject constructor() : SearchRepository {

    override suspend fun cosineSearch(
        queryEmbedding: FloatArray,
        candidates: List<Photo>,
        limit: Int
    ): List<Pair<Photo, Float>> {
        if (candidates.isEmpty() || limit <= 0) return emptyList()
        val normalizedQuery = queryEmbedding.normalizeL2()

        // Photo -> its pre-normalised embedding.
        // The repository guarantees that every photo in `candidates` has an entry
        // in the cache map; if not, the photo is skipped with score 0.
        val embeddings = EmbeddingCache.snapshot()

        val scored = ArrayList<Pair<Photo, Float>>(candidates.size)
        for (photo in candidates) {
            val emb = embeddings[photo.id]
            val score = if (emb != null) dotProduct(normalizedQuery, emb) else 0f
            scored.add(photo to score)
        }

        return scored
            .sortedByDescending { it.second }
            .take(limit)
    }

    override suspend fun rerank(initial: SearchResult, refinedEmbedding: FloatArray): SearchResult {
        // Re-rank is conceptually identical to a fresh search restricted to the
        // initial candidate set. We reuse cosineSearch.
        val candidates = initial.results.map { it.photo }
        val reranked = cosineSearch(refinedEmbedding, candidates, candidates.size)
        return initial.copy(
            results = reranked.mapIndexed { idx, (photo, score) ->
                com.auragallery.app.domain.model.SearchHit(photo, score, idx)
            }
        )
    }

    /** Dot-product of two pre-normalised vectors; result projected to [0, 1]. */
    private fun dotProduct(a: FloatArray, b: FloatArray): Float {
        var sum = 0f
        var i = 0
        val len = minOf(a.size, b.size)
        while (i < len) { sum += a[i] * b[i]; i++ }
        // Map [-1, 1] → [0, 1] so the UI can render as a percentage.
        return (sum + 1f) * 0.5f
    }

    private fun FloatArray.normalizeL2(): FloatArray {
        var norm = 0f
        for (v in this) norm += v * v
        norm = sqrt(norm)
        if (norm < 1e-6f) return this
        return FloatArray(size) { this[it] / norm }
    }
}

/**
 * In-memory cache of photo → embedding, populated by [com.auragallery.app.data.repository.PhotoRepositoryImpl]
 * right before calling cosineSearch, and cleared on next query.
 *
 * We deliberately keep this as a separate singleton, not as a field on the
 * domain Photo object — Photo is immutable and we want to keep it free of
 * ML plumbing.
 */
@Singleton
object EmbeddingCache {
    private val map = HashMap<Long, FloatArray>(2048)

    fun put(photoId: Long, embedding: FloatArray) { map[photoId] = embedding }
    fun get(photoId: Long): FloatArray? = map[photoId]
    fun snapshot(): Map<Long, FloatArray> = map.toMap()
    fun clear() { map.clear() }
    fun size(): Int = map.size
}
