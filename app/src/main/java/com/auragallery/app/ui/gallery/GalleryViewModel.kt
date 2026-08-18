package com.auragallery.app.ui.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auragallery.app.domain.model.IndexingStatus
import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.repository.PreferencesRepository
import com.auragallery.app.domain.usecase.GetGalleryUseCase
import com.auragallery.app.domain.usecase.GetIndexingStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GalleryUiState(
    val photos: List<Photo> = emptyList(),
    val groupedByDate: List<GalleryDateGroup> = emptyList(),
    val indexingStatus: IndexingStatus = IndexingStatus.Empty,
    val isRefreshing: Boolean = false,
    val isDownloadingModel: Boolean = false,
    val modelDownloadProgress: Float = 0f,
    val modelReady: Boolean = false,
)

data class GalleryDateGroup(val dateLabel: String, val dateKey: String, val photos: List<Photo>)

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val getGallery: GetGalleryUseCase,
    private val getIndexingStatus: GetIndexingStatusUseCase,
    private val preferencesRepository: PreferencesRepository,
    private val modelDownloader: com.auragallery.app.ai.ModelDownloader,
    private val clipEngine: com.auragallery.app.ai.ClipEngine,
) : ViewModel() {

    private val refreshing = MutableStateFlow(false)

    val uiState: StateFlow<GalleryUiState> =
        combine(
            getGallery(),
            getIndexingStatus(),
            refreshing,
        ) { photos, status, refreshing ->
            // Detect "downloading model" state by looking at the indexing status:
            // when the model is being downloaded, lastError is set to the download
            // message and processed/total represent percentage.
            val downloading = status.isRunning &&
                status.lastError?.startsWith("Downloading") == true
            val modelProgress = if (downloading && status.total > 0) {
                status.processed.toFloat() / status.total
            } else 0f
            GalleryUiState(
                photos = photos,
                groupedByDate = photos.groupByDate(),
                indexingStatus = status,
                isRefreshing = refreshing,
                isDownloadingModel = downloading,
                modelDownloadProgress = modelProgress,
                modelReady = clipEngine.isModelAvailable,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GalleryUiState(),
        )

    private fun List<Photo>.groupByDate(): List<GalleryDateGroup> {
        val df = java.text.SimpleDateFormat("EEEE, d MMMM yyyy", java.util.Locale.getDefault())
        val tz = java.util.TimeZone.getDefault()
        return groupBy { photo ->
            val cal = java.util.Calendar.getInstance(tz).apply {
                timeInMillis = photo.dateTakenSeconds * 1000
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        }.map { (dayStart, photos) ->
            GalleryDateGroup(
                dateLabel = df.format(java.util.Date(dayStart)),
                dateKey = dayStart.toString(),
                photos = photos,
            )
        }.sortedByDescending { it.dateKey.toLong() }
    }
}
