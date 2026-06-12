package com.agenda.ui.notepad

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenda.data.model.GlobalNoteEntity
import com.agenda.data.preferences.SettingsDataStore
import com.agenda.data.repository.GlobalNoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

private const val TAG = "NotepadViewModel"

data class NoteEditingState(
    val rowIndex: Int = -1,
    val text: String = "",
    val note: GlobalNoteEntity? = null,
    val textSize: Int = 2,
    val textColor: Int = 0,
    val emoji: String? = null,
    val isActive: Boolean = false
)

@HiltViewModel
class NotepadViewModel @Inject constructor(
    private val noteRepository: GlobalNoteRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val notes: StateFlow<List<GlobalNoteEntity>> = noteRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val separatorInterval: StateFlow<Int> = settingsDataStore.separatorInterval
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 7)

    val extraRows: StateFlow<Int> = settingsDataStore.extraRows
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _editingState = MutableStateFlow(NoteEditingState())
    val editingState: StateFlow<NoteEditingState> = _editingState

    private val saveMutex = Mutex()

    private val editingHistory = ArrayDeque<NoteEditingState>(50)
    private val editingFuture = ArrayDeque<NoteEditingState>(50)
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo

    private fun recordHistory() {
        val current = _editingState.value
        if (!current.isActive) return
        if (editingHistory.isNotEmpty() && editingHistory.last() == current) return
        editingHistory.addLast(current)
        editingFuture.clear()
        if (editingHistory.size > 50) editingHistory.removeFirst()
        _canUndo.value = editingHistory.size > 1
        _canRedo.value = false
    }

    fun undo() {
        if (editingHistory.size <= 1) return
        val current = editingHistory.removeLast()
        editingFuture.addFirst(current)
        _editingState.value = editingHistory.last()
        _canUndo.value = editingHistory.size > 1
        _canRedo.value = true
    }

    fun redo() {
        if (editingFuture.isEmpty()) return
        val next = editingFuture.removeFirst()
        editingHistory.addLast(next)
        _editingState.value = next
        _canUndo.value = true
        _canRedo.value = editingFuture.isNotEmpty()
    }

    fun startEdit(rowIndex: Int) {
        val current = _editingState.value
        if (current.isActive && current.rowIndex != rowIndex && current.text.isNotBlank()) {
            saveCurrentNote()
        }
        val existing = notes.value.find { it.orderIndex == rowIndex }
        val initial = NoteEditingState(
            rowIndex = rowIndex,
            text = existing?.text ?: "",
            note = existing,
            textSize = existing?.textSize ?: 2,
            textColor = existing?.textColor ?: 0,
            emoji = existing?.emoji,
            isActive = true
        )
        _editingState.value = initial
        editingHistory.clear()
        editingFuture.clear()
        editingHistory.addLast(initial)
        _canUndo.value = false
        _canRedo.value = false
    }

    fun updateEditText(newText: String) {
        _editingState.update { it.copy(text = newText) }
    }

    fun updateEditTextSize(size: Int) {
        _editingState.update { it.copy(textSize = size) }
        recordHistory()
    }

    fun updateEditTextColor(color: Int) {
        _editingState.update { it.copy(textColor = color) }
        recordHistory()
    }

    fun updateEditEmoji(emoji: String?) {
        _editingState.update { it.copy(emoji = emoji) }
        recordHistory()
    }

    fun saveCurrentNote() {
        val state = _editingState.value
        if (!state.isActive || state.rowIndex < 0 || state.text.isBlank()) return
        launchSave(state)
    }

    private fun launchSave(snapshot: NoteEditingState) {
        val savedRowIndex = snapshot.rowIndex
        viewModelScope.launch {
            saveMutex.withLock {
                val fresh = _editingState.value
                val stateToSave = when {
                    fresh.isActive && fresh.rowIndex == savedRowIndex && fresh.text.isNotBlank() -> fresh
                    snapshot.text.isNotBlank() -> snapshot
                    else -> return@withLock
                }
                val entityText = stateToSave.text.trim()
                if (entityText.isBlank()) return@withLock

                try {
                    if (stateToSave.note != null && stateToSave.note.id > 0L) {
                        noteRepository.update(
                            stateToSave.note.copy(
                                text = entityText,
                                textSize = stateToSave.textSize,
                                textColor = stateToSave.textColor,
                                emoji = stateToSave.emoji
                            )
                        )
                    } else {
                        val existing = noteRepository.getByRow(savedRowIndex)
                        if (existing != null) {
                            noteRepository.update(
                                existing.copy(
                                    text = entityText,
                                    textSize = stateToSave.textSize,
                                    textColor = stateToSave.textColor,
                                    emoji = stateToSave.emoji
                                )
                            )
                            _editingState.update { current ->
                                if (current.isActive && current.rowIndex == savedRowIndex) {
                                    current.copy(note = existing)
                                } else current
                            }
                        } else {
                            val newEntity = GlobalNoteEntity(
                                orderIndex = savedRowIndex,
                                text = entityText,
                                textSize = stateToSave.textSize,
                                textColor = stateToSave.textColor,
                                emoji = stateToSave.emoji
                            )
                            val newId = noteRepository.upsert(newEntity)
                            _editingState.update { current ->
                                if (current.isActive && current.rowIndex == savedRowIndex) {
                                    current.copy(note = newEntity.copy(id = newId))
                                } else current
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Errore salvataggio nota riga $savedRowIndex: ${e.message}")
                }
            }
        }
    }

    fun finishEdit() {
        val state = _editingState.value
        if (!state.isActive) {
            _editingState.value = NoteEditingState()
            return
        }
        if (state.text.isBlank()) {
            state.note?.let { deleteNote(it) }
        } else {
            saveCurrentNote()
        }
        _editingState.value = NoteEditingState()
    }

    fun clearEditing() {
        val state = _editingState.value
        if (!state.isActive) return
        if (state.text.isBlank()) {
            state.note?.let { deleteNote(it) }
        } else {
            saveCurrentNote()
        }
        _editingState.value = NoteEditingState()
    }

    fun handleFocusLost(rowIndex: Int) {
        val state = _editingState.value
        if (!state.isActive || state.rowIndex != rowIndex) return
        if (state.text.isBlank()) {
            state.note?.let { deleteNote(it) }
            _editingState.value = NoteEditingState()
        } else {
            saveCurrentNote()
        }
    }

    fun makeSubNote() {
        val state = _editingState.value
        if (state.rowIndex <= 0 || state.note == null) return
        val parent = notes.value.find { it.orderIndex == state.rowIndex - 1 } ?: return
        val updated = state.note.copy(parentNoteId = parent.id)
        _editingState.update { it.copy(note = updated) }
        viewModelScope.launch {
            try {
                noteRepository.update(updated)
            } catch (e: Exception) {
                Log.e(TAG, "Errore make sub-nota: ${e.message}")
            }
        }
    }

    fun toggleNoteCompletion(note: GlobalNoteEntity) {
        viewModelScope.launch {
            try {
                if (note.isCompleted) {
                    noteRepository.uncomplete(note.id)
                } else {
                    noteRepository.complete(note.id)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Errore toggle completamento: ${e.message}")
            }
        }
    }

    fun uncompleteNote(noteId: Long) {
        viewModelScope.launch {
            try {
                noteRepository.uncomplete(noteId)
            } catch (e: Exception) {
                Log.e(TAG, "Errore uncomplete: ${e.message}")
            }
        }
    }

    fun deleteNote(note: GlobalNoteEntity) {
        viewModelScope.launch {
            try {
                noteRepository.delete(note)
            } catch (e: Exception) {
                Log.e(TAG, "Errore eliminazione nota: ${e.message}")
            }
        }
    }

    fun restoreNote(note: GlobalNoteEntity) {
        viewModelScope.launch {
            try {
                noteRepository.upsert(note)
            } catch (e: Exception) {
                Log.e(TAG, "Errore ripristino nota: ${e.message}")
            }
        }
    }
}
