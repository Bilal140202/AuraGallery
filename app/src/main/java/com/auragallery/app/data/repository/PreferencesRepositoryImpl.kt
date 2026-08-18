package com.auragallery.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.auragallery.app.domain.model.UserPreferences
import com.auragallery.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val store: DataStore<Preferences>,
) : PreferencesRepository {

    override fun observe(): Flow<UserPreferences> = store.data.map { p ->
        UserPreferences(
            onlyIndexWhenCharging = p[KEY_INDEX_CHARGING] ?: true,
            batterySaverMode = p[KEY_BATTERY_SAVER] ?: true,
            dynamicColorEnabled = p[KEY_DYNAMIC_COLOR] ?: true,
            vaultEnabled = p[KEY_VAULT_ENABLED] ?: false,
            vaultSaltHex = p[KEY_VAULT_SALT],
            proUnlocked = p[KEY_PRO_UNLOCKED] ?: false,
            lastRebuildEpochSeconds = p[KEY_LAST_REBUILD] ?: 0L,
            recentSearches = (p[KEY_RECENT_SEARCHES] ?: emptySet()).toList(),
        )
    }

    override suspend fun setOnlyIndexWhenCharging(value: Boolean) {
        store.edit { it[KEY_INDEX_CHARGING] = value }
    }

    override suspend fun setBatterySaverMode(value: Boolean) {
        store.edit { it[KEY_BATTERY_SAVER] = value }
    }

    override suspend fun setDynamicColor(value: Boolean) {
        store.edit { it[KEY_DYNAMIC_COLOR] = value }
    }

    override suspend fun setVaultEnabled(value: Boolean, saltHex: String?) {
        store.edit {
            it[KEY_VAULT_ENABLED] = value
            if (saltHex != null) it[KEY_VAULT_SALT] = saltHex else it.remove(KEY_VAULT_SALT)
        }
    }

    override suspend fun setProUnlocked(value: Boolean) {
        store.edit { it[KEY_PRO_UNLOCKED] = value }
    }

    override suspend fun recordRebuildTime(epochSeconds: Long) {
        store.edit { it[KEY_LAST_REBUILD] = epochSeconds }
    }

    override suspend fun addRecentSearch(query: String) {
        store.edit { p ->
            val current = p[KEY_RECENT_SEARCHES] ?: emptySet()
            // Keep most-recent-first; we trim to 20 entries.
            val updated = (listOf(query) + current.filterNot { it.equals(query, ignoreCase = true) }).take(20).toSet()
            p[KEY_RECENT_SEARCHES] = updated
        }
    }

    override suspend fun clearRecentSearches() {
        store.edit { it.remove(KEY_RECENT_SEARCHES) }
    }

    companion object {
        private val KEY_INDEX_CHARGING = booleanPreferencesKey("index_when_charging")
        private val KEY_BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        private val KEY_VAULT_ENABLED = booleanPreferencesKey("vault_enabled")
        private val KEY_VAULT_SALT = stringPreferencesKey("vault_salt")
        private val KEY_PRO_UNLOCKED = booleanPreferencesKey("pro_unlocked")
        private val KEY_LAST_REBUILD = longPreferencesKey("last_rebuild_epoch")
        private val KEY_RECENT_SEARCHES = stringSetPreferencesKey("recent_searches")
    }
}
