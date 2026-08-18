package com.auragallery.app.domain.model

import androidx.compose.runtime.Immutable

/**
 * A user-issued natural-language search query plus the result set the engine returned.
 *
 * @property query Raw text typed by the user.
 * @property results Ordered by descending cosine similarity to the text embedding.
 * @property durationMillis How long the local vector search took (for UI display).
 * @property totalIndexed Number of photos that were searchable at query time.
 */
@Immutable
data class SearchResult(
    val query: String,
    val results: List<SearchHit>,
    val durationMillis: Long,
    val totalIndexed: Int,
) {
    val isEmpty get() = results.isEmpty()
    val isPartial get() = results.size < totalIndexed && results.isNotEmpty()
}

/**
 * One matching photo with its similarity score.
 *
 * @property photo The matched photo.
 * @property score Cosine similarity in [0f, 1f]. 1.0 = identical embeddings.
 * @property rank 0-based ordinal position in the result list.
 */
@Immutable
data class SearchHit(
    val photo: Photo,
    val score: Float,
    val rank: Int,
)
