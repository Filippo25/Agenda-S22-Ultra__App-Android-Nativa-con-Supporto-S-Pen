package com.agenda.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenda.data.preferences.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val themeMode: StateFlow<Int> = settingsDataStore.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val separatorInterval: StateFlow<Int> = settingsDataStore.separatorInterval
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 7)

    val extraRows: StateFlow<Int> = settingsDataStore.extraRows
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setThemeMode(mode: Int) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
    }

    fun setSeparatorInterval(interval: Int) {
        viewModelScope.launch { settingsDataStore.setSeparatorInterval(interval) }
    }

    fun setExtraRows(rows: Int) {
        viewModelScope.launch { settingsDataStore.setExtraRows(rows) }
    }
}
