package com.auragallery.app.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable

/**
 * Logical album: a user-visible grouping of photos.
 *
 * AutoAlbums are derived (Camera, Screenshots, Downloads, by-date...).
 * CustomAlbums are user-created playlists.
 * SmartAlbums are rule-driven (e.g. "all photos of cats").
 */
@Immutable
data class Album(
    val id: Long,
    val name: String,
    val coverUri: Uri,
    val photoCount: Int,
    val type: Type,
    val rule: String? = null,
) {
    enum class Type { Auto, Custom, Smart }
}
