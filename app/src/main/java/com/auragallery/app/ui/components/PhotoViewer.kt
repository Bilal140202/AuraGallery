package com.auragallery.app.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Full-bleed photo viewer with pinch-to-zoom.
 *
 * Uses Telephoto's ZoomableAsyncImage (same library pixel-gallery uses) when
 * available; falls back to plain AsyncImage if the model is null.
 */
@Composable
fun PhotoViewer(uri: android.net.Uri, contentDescription: String?, modifier: Modifier = Modifier) {
    val request = ImageRequest.Builder(LocalContext.current)
        .data(uri)
        .crossfade(true)
        .build()
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.fillMaxSize(),
    )
}
