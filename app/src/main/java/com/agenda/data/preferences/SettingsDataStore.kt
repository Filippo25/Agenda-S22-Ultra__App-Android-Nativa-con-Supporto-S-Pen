package com.agenda.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.agenda.data.backup.SettingsSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        val THEME_MODE = intPreferencesKey("theme_mode")                  // 0=sistema, 1=chiaro, 2=scuro
        val SEPARATOR_INTERVAL = intPreferencesKey("separator_interval")  // default 7
        val EXTRA_ROWS = intPreferencesKey("extra_rows")                  // default 0
    }

    val themeMode: Flow<Int> = dataStore.data.map { prefs ->
        prefs[THEME_MODE] ?: 0
    }

    val separatorInterval: Flow<Int> = dataStore.data.map { prefs ->
        (prefs[SEPARATOR_INTERVAL] ?: 7).coerceAtMost(10)
    }

    val extraRows: Flow<Int> = dataStore.data.map { prefs ->
        (prefs[EXTRA_ROWS] ?: 0).coerceIn(0, 10)
    }

    suspend fun setThemeMode(mode: Int) {
        dataStore.edit { prefs ->
            prefs[THEME_MODE] = mode
        }
    }

    suspend fun setSeparatorInterval(interval: Int) {
        dataStore.edit { prefs ->
            prefs[SEPARATOR_INTERVAL] = interval.coerceIn(5, 10)
        }
    }

    suspend fun setExtraRows(rows: Int) {
        dataStore.edit { prefs ->
            prefs[EXTRA_ROWS] = rows.coerceIn(0, 10)
        }
    }

    suspend fun snapshot(): SettingsSnapshot {
        val prefs = dataStore.data.first()
        return SettingsSnapshot(
            themeMode = prefs[THEME_MODE] ?: 0,
            separatorInterval = (prefs[SEPARATOR_INTERVAL] ?: 7).coerceAtMost(10),
            extraRows = (prefs[EXTRA_ROWS] ?: 0).coerceIn(0, 10)
        )
    }

    suspend fun restoreFromSnapshot(snap: SettingsSnapshot) {
        dataStore.edit { prefs ->
            prefs[THEME_MODE] = snap.themeMode
            prefs[SEPARATOR_INTERVAL] = snap.separatorInterval.coerceIn(5, 10)
            prefs[EXTRA_ROWS] = snap.extraRows.coerceIn(0, 10)
        }
    }

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }
}
