package com.agenda.ui.notepad

import com.agenda.data.model.NotepadStrokeEntity

class NotepadStrokeManager {
    private val undoStack = mutableListOf<NotepadStrokeEntity>()
    private val redoStack = mutableListOf<NotepadStrokeEntity>()

    fun recordStroke(stroke: NotepadStrokeEntity) {
        undoStack.add(stroke)
        redoStack.clear()
    }

    fun recordErase(stroke: NotepadStrokeEntity) {
        undoStack.add(stroke.copy(id = -stroke.id))
        redoStack.clear()
    }

    fun undo(): UndoAction? {
        val action = undoStack.removeLastOrNull() ?: return null
        redoStack.add(action)
        return if (action.id < 0) {
            UndoAction.Restore(action.copy(id = -action.id))
        } else {
            UndoAction.Delete(action)
        }
    }

    fun redo(): UndoAction? {
        val action = redoStack.removeLastOrNull() ?: return null
        undoStack.add(action)
        return if (action.id < 0) {
            UndoAction.Delete(action.copy(id = -action.id))
        } else {
            UndoAction.Restore(action)
        }
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    sealed class UndoAction {
        data class Delete(val stroke: NotepadStrokeEntity) : UndoAction()
        data class Restore(val stroke: NotepadStrokeEntity) : UndoAction()
    }
}
