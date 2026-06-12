package com.agenda.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenda.data.backup.BackupRepository
import com.agenda.data.backup.ImportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

sealed class DataMgmtState {
    object Idle : DataMgmtState()
    object Exporting : DataMgmtState()
    object Importing : DataMgmtState()
    object Resetting : DataMgmtState()
    data class Success(val message: String) : DataMgmtState()
    data class Error(val message: String) : DataMgmtState()
}

@HiltViewModel
class DataManagementViewModel @Inject constructor(
    private val backupRepository: BackupRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow<DataMgmtState>(DataMgmtState.Idle)
    val state: StateFlow<DataMgmtState> = _state.asStateFlow()

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            _state.value = DataMgmtState.Exporting
            withContext(Dispatchers.IO) {
                try {
                    val payload = backupRepository.exportAll()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: throw IOException("Impossibile aprire il file in scrittura")
                    _state.value = DataMgmtState.Success("Backup esportato")
                } catch (e: Exception) {
                    _state.value = DataMgmtState.Error("Errore export: ${e.message}")
                }
            }
        }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            _state.value = DataMgmtState.Importing
            withContext(Dispatchers.IO) {
                try {
                    val text = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IOException("Impossibile aprire il file in lettura")

                    when (val result = backupRepository.importAll(text)) {
                        is ImportResult.Success ->
                            _state.value = DataMgmtState.Success("Backup importato con successo")
                        is ImportResult.Error ->
                            _state.value = DataMgmtState.Error(result.message)
                        is ImportResult.IncompatibleSchema ->
                            _state.value = DataMgmtState.Error(
                                "Backup incompatibile (schema ${result.backupSchema}, atteso ${result.currentSchema})"
                            )
                    }
                } catch (e: Exception) {
                    _state.value = DataMgmtState.Error("Errore import: ${e.message}")
                }
            }
        }
    }

    fun wipeAll() {
        viewModelScope.launch {
            _state.value = DataMgmtState.Resetting
            withContext(Dispatchers.IO) {
                try {
                    backupRepository.wipeEverything()
                    _state.value = DataMgmtState.Success("Tutti i dati eliminati")
                } catch (e: Exception) {
                    _state.value = DataMgmtState.Error("Errore reset: ${e.message}")
                }
            }
        }
    }

    fun consumeState() {
        _state.value = DataMgmtState.Idle
    }
}
