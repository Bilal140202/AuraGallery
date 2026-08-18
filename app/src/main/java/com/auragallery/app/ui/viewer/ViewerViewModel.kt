package com.auragallery.app.ui.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.model.SearchHit
import com.auragallery.app.domain.repository.PhotoRepository
import com.auragallery.app.domain.usecase.SearchPhotosUseCase
import com.auragallery.app.domain.usecase.TrashPhotoUseCase
import com.auragallery.app.domain.usecase.VaultPhotoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ViewerUiState(
    val photo: Photo? = null,
    val similar: List<SearchHit> = emptyList(),
    val showInfo: Boolean = false,
    val isFindingSimilar: Boolean = false,
)

@HiltViewModel
class ViewerViewModel @Inject constructor(
    private val photoRepository: PhotoRepository,
    private val searchPhotos: SearchPhotosUseCase,
    private val trashPhoto: TrashPhotoUseCase,
    private val vaultPhoto: VaultPhotoUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ViewerUiState())
    val state: StateFlow<ViewerUiState> = _state.asStateFlow()

    fun load(photoId: Long) {
        viewModelScope.launch {
            val photo = photoRepository.observeGalleryPhotos()
            _state.value = _state.value.copy(photo = null)
        }
    }

    fun toggleInfo() {
        _state.value = _state.value.copy(showInfo = !_state.value.showInfo)
    }

    fun findSimilar() {
        val photo = _state.value.photo ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isFindingSimilar = true)
            try {
                val hits = searchPhotos.similarTo(photo.id)
                _state.value = _state.value.copy(similar = hits)
            } finally {
                _state.value = _state.value.copy(isFindingSimilar = false)
            }
        }
    }

    fun trash(photo: Photo, onDone: () -> Unit) {
        viewModelScope.launch {
            trashPhoto(photo)
            onDone()
        }
    }

    fun vault(photo: Photo, onDone: () -> Unit) {
        viewModelScope.launch {
            vaultPhoto(photo)
            onDone()
        }
    }
}
