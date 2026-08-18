package com.auragallery.app.domain.repository

import com.auragallery.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    fun observe(): Flow<UserPreferences>
    suspend fun setOnlyIndexWhenCharging(value: Boolean)
    suspend fun setBatterySaverMode(value: Boolean)
    suspend fun setDynamicColor(value: Boolean)
    suspend fun setVaultEnabled(value: Boolean, saltHex: String?)
    suspend fun setProUnlocked(value: Boolean)
    suspend fun recordRebuildTime(epochSeconds: Long)
    suspend fun addRecentSearch(query: String)
    suspend fun clearRecentSearches()
}
