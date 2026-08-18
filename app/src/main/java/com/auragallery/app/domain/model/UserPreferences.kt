package com.auragallery.app.domain.model

import androidx.compose.runtime.Immutable

/**
 * Application-wide user preferences backed by DataStore.
 *
 * All fields have safe defaults so the app is fully usable on first launch.
 */
@Immutable
data class UserPreferences(
    val onlyIndexWhenCharging: Boolean = true,
    val batterySaverMode: Boolean = true,
    val dynamicColorEnabled: Boolean = true,
    val vaultEnabled: Boolean = false,
    val vaultSaltHex: String? = null,
    val proUnlocked: Boolean = false,
    val lastRebuildEpochSeconds: Long = 0L,
    val recentSearches: List<String> = emptyList(),
)
