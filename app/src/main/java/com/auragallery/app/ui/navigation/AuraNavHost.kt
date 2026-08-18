package com.auragallery.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.auragallery.app.ui.components.AuraBottomBar
import com.auragallery.app.ui.gallery.GalleryScreen
import com.auragallery.app.ui.search.SearchScreen
import com.auragallery.app.ui.settings.SettingsScreen
import com.auragallery.app.ui.viewer.ViewerScreen
import com.auragallery.app.ui.albums.AlbumsScreen
import com.auragallery.app.ui.trash.TrashScreen
import com.auragallery.app.ui.vault.VaultScreen

@Composable
fun AuraGalleryApp() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                AuraBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { dest ->
                        nav.navigate(dest.route) {
                            popUpTo(nav.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { inner ->
        AuraNavHost(nav, inner)
    }
}

@Composable
private fun AuraNavHost(nav: NavHostController, padding: PaddingValues) {
    NavHost(
        navController = nav,
        startDestination = TopLevelDestination.Gallery.route,
        modifier = Modifier.padding(padding),
        enterTransition = { fadeIn(tween(220)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(220)) },
        exitTransition = { fadeOut(tween(180)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(220)) },
        popExitTransition = { fadeOut(tween(180)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(180)) },
    ) {
        composable(TopLevelDestination.Gallery.route) {
            GalleryScreen(onPhotoClick = { nav.navigate(DetailRoutes.viewer(it.id)) })
        }
        composable(TopLevelDestination.Search.route) {
            SearchScreen(onPhotoClick = { nav.navigate(DetailRoutes.viewer(it.id)) })
        }
        composable(TopLevelDestination.Albums.route) {
            AlbumsScreen(onPhotoClick = { nav.navigate(DetailRoutes.viewer(it.id)) })
        }
        composable(TopLevelDestination.Settings.route) {
            SettingsScreen(
                onRebuildIndex = { /* delegated to viewmodel */ },
                onOpenOss = { nav.navigate(DetailRoutes.OSS) },
                onOpenProUnlock = { nav.navigate(DetailRoutes.PRO_UNLOCK) },
            )
        }
        composable(
            route = DetailRoutes.VIEWER,
            arguments = listOf(navArgument("photoId") { type = NavType.LongType }),
        ) { entry ->
            ViewerScreen(
                photoId = entry.arguments?.getLong("photoId") ?: -1L,
                onBack = { nav.popBackStack() },
            )
        }
        composable(DetailRoutes.TRASH) { TrashScreen(onBack = { nav.popBackStack() }) }
        composable(DetailRoutes.VAULT) { VaultScreen(onBack = { nav.popBackStack() }) }
        composable(DetailRoutes.PRO_UNLOCK) { com.auragallery.app.ui.settings.ProUnlockScreen(onBack = { nav.popBackStack() }) }
        composable(DetailRoutes.OSS) { com.auragallery.app.ui.settings.OssLicensesScreen(onBack = { nav.popBackStack() }) }
    }
}
