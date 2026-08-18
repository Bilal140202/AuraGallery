package com.auragallery.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.model.SearchHit
import com.auragallery.app.domain.model.SearchResult
import com.auragallery.app.domain.repository.PreferencesRepository
import com.auragallery.app.domain.usecase.SearchPhotosUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val result: SearchResult? = null,
    val recentSearches: List<String> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val error: String? = null,
) {
    val hasResults: Boolean get() = (result?.results?.isNotEmpty() == true)
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchPhotos: SearchPhotosUseCase,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val searchingFlow = MutableStateFlow(false)
    private val resultFlow = MutableStateFlow<SearchResult?>(null)
    private val errorFlow = MutableStateFlow<String?>(null)

    private var searchJob: Job? = null

    val uiState: StateFlow<SearchUiState> = combine(
        queryFlow, searchingFlow, resultFlow, errorFlow, preferencesRepository.observe()
    ) { query, searching, result, error, prefs ->
        SearchUiState(
            query = query,
            isSearching = searching,
            result = result,
            recentSearches = prefs.recentSearches,
            suggestions = SUGGESTIONS.filter { it !in prefs.recentSearches }.take(4),
            error = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    fun onQueryChange(text: String) {
        queryFlow.value = text
        if (text.isBlank()) {
            searchJob?.cancel()
            searchingFlow.value = false
            resultFlow.value = null
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            searchingFlow.value = true
            errorFlow.value = null
            try {
                kotlinx.coroutines.delay(180)  // debounce
                val result = searchPhotos(text)
                resultFlow.value = result
                if (result.results.isNotEmpty()) {
                    preferencesRepository.addRecentSearch(text.trim())
                }
            } catch (t: Throwable) {
                errorFlow.value = t.message ?: "Search failed"
            } finally {
                searchingFlow.value = false
            }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { preferencesRepository.clearRecentSearches() }
    }

    fun clearQuery() {
        queryFlow.value = ""
        resultFlow.value = null
    }

    companion object {
        private val SUGGESTIONS = listOf(
            "red shoes",
            "birthday cake",
            "beach at sunset",
            "white cat on a sofa",
            "mountain landscape",
            "city skyline at night",
            "smiling face",
            "blue car",
        )
    }
}
