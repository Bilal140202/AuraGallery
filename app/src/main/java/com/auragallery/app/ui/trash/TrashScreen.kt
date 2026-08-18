package com.auragallery.app.ui.trash

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.auragallery.app.R
import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.usecase.GetGalleryUseCase
import com.auragallery.app.domain.usecase.TrashPhotoUseCase
import com.auragallery.app.ui.components.PhotoTile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrashViewModel @Inject constructor(
    getGallery: GetGalleryUseCase,
    private val trashPhoto: TrashPhotoUseCase,
) : ViewModel() {
    val photos: StateFlow<List<Photo>> = getGallery.trashed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun restore(photoId: Long) = viewModelScope.launch { trashPhoto.restore(photoId) }
    fun deleteForever(photoId: Long) = viewModelScope.launch { trashPhoto.deletePermanently(photoId) }
    fun emptyTrash() = viewModelScope.launch { trashPhoto.emptyTrash() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    onBack: () -> Unit,
    viewModel: TrashViewModel = hiltViewModel(),
) {
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.trash_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null) }
                },
                actions = {
                    IconButton(onClick = { viewModel.emptyTrash() }) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = stringResource(R.string.trash_action_empty))
                    }
                }
            )
        }
    ) { inner ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 100.dp),
            modifier = Modifier.fillMaxSize().padding(inner),
        ) {
            items(photos, key = { it.id }) { photo ->
                PhotoTile(
                    photo = photo,
                    onClick = { viewModel.restore(photo.id) },
                    onLongClick = { viewModel.deleteForever(photo.id) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
