package com.auragallery.app.domain.repository

import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.model.SearchResult

interface SearchRepository {
    /**
     * Pure-CPU cosine similarity scan over all indexed photo embeddings.
     *
     * Returns pairs of (photo, similarityScore). The list is sorted descending by score
     * and truncated to [limit]. Score is in [0f, 1f].
     *
     * Implementation note: the score is (1 + cos)/2 to project [-1,1] into [0,1]
     * so it can be rendered as a percentage to the user.
     */
    suspend fun cosineSearch(
        queryEmbedding: FloatArray,
        candidates: List<Photo>,
        limit: Int
    ): List<Pair<Photo, Float>>

    /** Re-ranks an existing result set against a refined query embedding. */
    suspend fun rerank(
        initial: SearchResult,
        refinedEmbedding: FloatArray
    ): SearchResult
}
