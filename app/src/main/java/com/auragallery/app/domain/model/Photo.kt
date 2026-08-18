package com.auragallery.app.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable

/**
 * A photo or video item from the local MediaStore, augmented with indexing state.
 *
 * @property id MediaStore-scoped stable id.
 * @property uri ContentUri to the file.
 * @property displayName Human-readable file name (e.g. "IMG_2024_03_12.jpg").
 * @property dateTakenSeconds Epoch seconds of original capture time.
 * @property sizeBytes File size on disk.
 * @property width Source pixel width.
 * @property height Source pixel height.
 * @property mimeType Mime type ("image/jpeg", "video/mp4"...).
 * @property isVideo True if video (so we render a play badge in the grid).
 * @property bucketName Source folder name ("Camera", "Screenshots"...).
 * @property embeddingState Whether this photo has been processed by the CLIP encoder.
 */
@Immutable
data class Photo(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val dateTakenSeconds: Long,
    val dateAddedSeconds: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val isVideo: Boolean,
    val bucketName: String,
    val bucketId: Long,
    val embeddingState: EmbeddingState = EmbeddingState.Pending,
    val durationMillis: Long? = null,
) {
    val aspectRatio: Float get() = if (height > 0) width.toFloat() / height else 1f
}

/** Lifecycle of a single photo's CLIP embedding. */
enum class EmbeddingState {
    /** Photo exists on disk, not yet seen by the indexer. */
    Pending,
    /** Indexer is currently encoding this photo. */
    Indexing,
    /** Embedding written to Room, photo is searchable. */
    Indexed,
    /** Indexing failed (corrupt file, OOM, etc.) and was marked to retry. */
    Failed,
    /** User moved this photo to the secure vault; hidden from main gallery. */
    InVault,
    /** User trashed this photo; will be purged after 30 days. */
    Trashed,
}
