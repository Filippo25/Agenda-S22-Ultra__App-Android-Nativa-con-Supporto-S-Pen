package com.agenda.ui.drawing

import com.agenda.data.model.DrawingStrokeEntity

// Gestisce undo/redo per i tratti disegno
class StrokeManager {
    private val undoStack = mutableListOf<DrawingStrokeEntity>()
    private val redoStack = mutableListOf<DrawingStrokeEntity>()

    fun recordStroke(stroke: DrawingStrokeEntity) {
        undoStack.add(stroke)
        redoStack.clear()
    }

    fun recordErase(stroke: DrawingStrokeEntity) {
        undoStack.add(stroke.copy(id = -stroke.id)) // ID negativo indica cancellazione
        redoStack.clear()
    }

    fun undo(): UndoAction? {
        val action = undoStack.removeLastOrNull() ?: return null
        redoStack.add(action)
        return if (action.id < 0) {
            // Era una cancellazione -> ripristina il tratto
            UndoAction.Restore(action.copy(id = -action.id))
        } else {
            // Era un disegno -> elimina il tratto
            UndoAction.Delete(action)
        }
    }

    fun redo(): UndoAction? {
        val action = redoStack.removeLastOrNull() ?: return null
        undoStack.add(action)
        return if (action.id < 0) {
            // Era una cancellazione -> ri-cancella
            UndoAction.Delete(action.copy(id = -action.id))
        } else {
            // Era un disegno -> ri-disegna
            UndoAction.Restore(action)
        }
    }

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    sealed class UndoAction {
        data class Delete(val stroke: DrawingStrokeEntity) : UndoAction()
        data class Restore(val stroke: DrawingStrokeEntity) : UndoAction()
    }
}
