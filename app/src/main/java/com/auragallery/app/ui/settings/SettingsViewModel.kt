package com.auragallery.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auragallery.app.domain.model.IndexingStatus
import com.auragallery.app.domain.model.UserPreferences
import com.auragallery.app.domain.repository.PreferencesRepository
import com.auragallery.app.domain.usecase.GetIndexingStatusUseCase
import com.auragallery.app.domain.usecase.RebuildIndexUseCase
import com.auragallery.app.service.IndexingScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val prefs: UserPreferences = UserPreferences(),
    val indexing: IndexingStatus = IndexingStatus.Empty,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val getIndexingStatus: GetIndexingStatusUseCase,
    private val rebuildIndex: RebuildIndexUseCase,
    private val indexingScheduler: IndexingScheduler,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.observe(),
        getIndexingStatus(),
    ) { prefs, status ->
        SettingsUiState(prefs = prefs, indexing = status)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setOnlyCharging(value: Boolean) = viewModelScope.launch { preferencesRepository.setOnlyIndexWhenCharging(value) }
    fun setBatterySaver(value: Boolean) = viewModelScope.launch { preferencesRepository.setBatterySaverMode(value) }
    fun setDynamicColor(value: Boolean) = viewModelScope.launch { preferencesRepository.setDynamicColor(value) }
    fun setVaultEnabled(value: Boolean) = viewModelScope.launch { preferencesRepository.setVaultEnabled(value, null) }
    fun setProUnlocked(value: Boolean) = viewModelScope.launch { preferencesRepository.setProUnlocked(value) }

    fun rebuildIndexNow() = viewModelScope.launch {
        indexingScheduler.scheduleOneTime(force = true)
    }
}

@HiltViewModel
class ProUnlockViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {
    fun unlock() = viewModelScope.launch {
        // NOTE: in production, this is gated by Google Play Billing. For local-first dev
        // we set the flag directly so the dev build can exercise the pro path.
        preferencesRepository.setProUnlocked(true)
    }
}
