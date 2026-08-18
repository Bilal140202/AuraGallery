package com.auragallery.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopLevelDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelRes: Int,
) {
    Gallery(
        route = "gallery",
        selectedIcon = Icons.Rounded.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        labelRes = com.auragallery.app.R.string.nav_gallery,
    ),
    Search(
        route = "search",
        selectedIcon = Icons.Rounded.Search,
        unselectedIcon = Icons.Outlined.Search,
        labelRes = com.auragallery.app.R.string.nav_search,
    ),
    Albums(
        route = "albums",
        selectedIcon = Icons.Rounded.Collections,
        unselectedIcon = Icons.Outlined.Collections,
        labelRes = com.auragallery.app.R.string.nav_albums,
    ),
    Settings(
        route = "settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        labelRes = com.auragallery.app.R.string.nav_settings,
    );

    companion object {
        val entries get() = listOf(Gallery, Search, Albums, Settings)
    }
}

/** Extra detail routes that aren't in the bottom nav. */
object DetailRoutes {
    const val VIEWER = "viewer/{photoId}"
    fun viewer(photoId: Long) = "viewer/$photoId"

    const val TRASH = "trash"
    const val VAULT = "vault"
    const val PRO_UNLOCK = "pro_unlock"
    const val OSS = "oss"
}
