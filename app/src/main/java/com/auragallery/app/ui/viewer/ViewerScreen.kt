package com.auragallery.app.ui.viewer

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.auragallery.app.R
import com.auragallery.app.ui.components.PhotoTile
import com.auragallery.app.ui.components.PhotoViewer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    photoId: Long,
    onBack: () -> Unit,
    viewModel: ViewerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(photoId) { viewModel.load(photoId) }

    val photo = state.photo
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(photo?.displayName ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.findSimilar() }) {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.viewer_action_similar))
                    }
                    IconButton(onClick = { viewModel.toggleInfo() }) {
                        Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.viewer_action_info))
                    }
                    IconButton(onClick = {
                        photo?.let { p ->
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = p.mimeType
                                putExtra(Intent.EXTRA_STREAM, p.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, null))
                        }
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.viewer_action_share))
                    }
                    IconButton(onClick = { viewModel.trash(photo!!) { onBack() } }) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.viewer_action_trash))
                    }
                    IconButton(onClick = { viewModel.vault(photo!!) { onBack() } }) {
                        Icon(Icons.Rounded.Lock, contentDescription = stringResource(R.string.viewer_action_vault))
                    }
                }
            )
        }
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
            if (photo != null) {
                PhotoViewer(uri = photo.uri, contentDescription = photo.displayName)
            }

            if (state.isFindingSimilar) {
                ModalBottomSheet(onDismissRequest = { /* show loading */ }) {
                    Text("Finding similar photos…")
                }
            }

            if (state.showInfo && photo != null) {
                val sheetState = rememberModalBottomSheetState()
                ModalBottomSheet(
                    onDismissRequest = { viewModel.toggleInfo() },
                    sheetState = sheetState,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(R.string.viewer_info_title), style = MaterialTheme.typography.titleMedium)
                        InfoRow(stringResource(R.string.viewer_info_path), photo.displayName)
                        InfoRow(stringResource(R.string.viewer_info_date), java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(photo.dateTakenSeconds * 1000)))
                        InfoRow(stringResource(R.string.viewer_info_size), humanReadableSize(photo.sizeBytes))
                        InfoRow(stringResource(R.string.viewer_info_dimensions), "${photo.width} × ${photo.height}")
                    }
                }
            }

            // Similar photos strip
            if (state.similar.isNotEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 96.dp),
                    contentPadding = PaddingValues(2.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(top = 60.dp),
                ) {
                    items(state.similar, key = { it.photo.id }) { hit ->
                        PhotoTile(photo = hit.photo, onClick = {}, onLongClick = {}, modifier = Modifier.size(96.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun humanReadableSize(bytes: Long): String {
    val kb = 1024.0
    val mb = kb * 1024
    val gb = mb * 1024
    return when {
        bytes < kb -> "$bytes B"
        bytes < mb -> "%.1f KB".format(bytes / kb)
        bytes < gb -> "%.1f MB".format(bytes / mb)
        else -> "%.2f GB".format(bytes / gb)
    }
}
