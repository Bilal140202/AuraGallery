package com.auragallery.app.ui.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auragallery.app.R
import com.auragallery.app.domain.model.Photo
import com.auragallery.app.ui.components.DateHeader
import com.auragallery.app.ui.components.EmptyState
import com.auragallery.app.ui.components.IndexingProgressStrip
import com.auragallery.app.ui.components.PhotoTile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    onPhotoClick: (Photo) -> Unit,
    viewModel: GalleryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scrollBehavior = androidx.compose.material3.TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = "Photos",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
            // Model download banner (shown only while CLIP models are being fetched).
            if (state.isDownloadingModel) {
                IndexingProgressStrip(
                    progress = state.modelDownloadProgress,
                    label = "Downloading on-device AI… ${(state.modelDownloadProgress * 100).toInt()}%",
                )
            } else if (state.indexingStatus.isRunning && state.photos.isNotEmpty()) {
                IndexingProgressStrip(
                    progress = state.indexingStatus.progress,
                    label = if (state.indexingStatus.total > 0)
                        "Indexed ${state.indexingStatus.processed} of ${state.indexingStatus.total}"
                    else "Reading photos…",
                )
            }

            if (state.photos.isEmpty() && !state.indexingStatus.isRunning) {
                EmptyState(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = stringResource(R.string.gallery_empty_title),
                    body = stringResource(R.string.gallery_empty_body),
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = 100.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    state.groupedByDate.forEach { group ->
                        item(key = "header-${group.dateKey}") {
                            DateHeader(
                                dateLabel = group.dateLabel,
                                count = group.photos.size,
                            )
                        }
                        items(
                            items = group.photos.chunked(3),
                            key = { chunk -> "row-${group.dateKey}-${chunk.first().id}" },
                        ) { row ->
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                row.forEach { photo ->
                                    PhotoTile(
                                        photo = photo,
                                        onClick = { onPhotoClick(photo) },
                                        onLongClick = { /* selection mode in v2 */ },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(3 - row.size) {
                                    Box(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun stringResource(id: Int): String = androidx.compose.ui.res.stringResource(id)
