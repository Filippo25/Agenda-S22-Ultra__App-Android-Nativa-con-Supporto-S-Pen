package com.agenda.ui.notepad

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenda.data.model.NotepadStrokeEntity
import com.agenda.data.model.StrokePoint
import com.agenda.data.repository.NotepadStrokeRepository
import com.agenda.ui.theme.StrokeBlack
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

private const val TAG = "NotepadDrawingViewModel"

@HiltViewModel
class NotepadDrawingViewModel @Inject constructor(
    private val strokeRepository: NotepadStrokeRepository
) : ViewModel() {

    private val strokeManager = NotepadStrokeManager()
    private val pointBuffer = ArrayList<StrokePoint>(512)

    private val _currentStrokePoints = MutableStateFlow<List<StrokePoint>>(emptyList())
    val currentStrokePoints: StateFlow<List<StrokePoint>> = _currentStrokePoints

    private val _penColor = MutableStateFlow(StrokeBlack.toArgb())
    val penColor: StateFlow<Int> = _penColor

    private val _penThickness = MutableStateFlow(4f)
    val penThickness: StateFlow<Float> = _penThickness

    private val _isEraserMode = MutableStateFlow(false)
    val isEraserMode: StateFlow<Boolean> = _isEraserMode

    private val _showToolbar = MutableStateFlow(false)
    val showToolbar: StateFlow<Boolean> = _showToolbar

    private var eraseJob: Job? = null

    fun getStrokesFlow(): Flow<List<NotepadStrokeEntity>> = strokeRepository.observeAll()

    fun updateDefaultColor(isDarkTheme: Boolean) {
        val current = _penColor.value
        val black = StrokeBlack.toArgb()
        val white = Color.White.toArgb()
        if (current == black || current == white) {
            _penColor.value = if (isDarkTheme) white else black
        }
    }

    fun startStroke(x: Float, y: Float) {
        _showToolbar.value = true
        pointBuffer.clear()
        pointBuffer.add(StrokePoint(x, y))
        _currentStrokePoints.value = listOf(StrokePoint(x, y))
    }

    fun addPoint(x: Float, y: Float) {
        pointBuffer.add(StrokePoint(x, y))
        _currentStrokePoints.value = pointBuffer.toList()
    }

    fun finishStroke() {
        val points = pointBuffer.toList()
        pointBuffer.clear()
        _currentStrokePoints.value = emptyList()
        if (points.size < 2) return

        viewModelScope.launch {
            try {
                val entity = NotepadStrokeEntity(
                    pathData = Json.encodeToString(points),
                    color = _penColor.value,
                    strokeWidth = _penThickness.value,
                    orderIndex = strokeRepository.getNextOrderIndex()
                )
                val id = strokeRepository.insertStroke(entity)
                strokeManager.recordStroke(entity.copy(id = id))
            } catch (e: Exception) {
                Log.e(TAG, "Errore salvataggio tratto: ${e.message}")
            }
        }
    }

    fun eraseStrokeAt(x: Float, y: Float) {
        val threshold = 20f
        eraseJob?.cancel()
        eraseJob = viewModelScope.launch {
            try {
                val strokes = strokeRepository.getAllOnce()
                for (stroke in strokes) {
                    val points = try {
                        Json.decodeFromString<List<StrokePoint>>(stroke.pathData)
                    } catch (_: Exception) { continue }

                    for (point in points) {
                        val dx = point.x - x
                        val dy = point.y - y
                        if (dx * dx + dy * dy < threshold * threshold) {
                            strokeRepository.deleteStroke(stroke)
                            strokeManager.recordErase(stroke)
                            return@launch
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e(TAG, "Errore gomma: ${e.message}")
            }
        }
    }

    fun setPenColor(color: Int) { _penColor.value = color }
    fun setPenThickness(thickness: Float) { _penThickness.value = thickness }
    fun toggleEraser() { _isEraserMode.value = !_isEraserMode.value }
    fun setEraserMode(enabled: Boolean) { _isEraserMode.value = enabled }
    fun showToolbar() { _showToolbar.value = true }
    fun hideToolbar() { _showToolbar.value = false }

    fun undo() {
        viewModelScope.launch {
            try {
                val action = strokeManager.undo()
                if (action != null) {
                    when (action) {
                        is NotepadStrokeManager.UndoAction.Delete -> strokeRepository.deleteStroke(action.stroke)
                        is NotepadStrokeManager.UndoAction.Restore -> strokeRepository.insertStroke(action.stroke)
                    }
                } else {
                    val last = strokeRepository.getLastStroke()
                    if (last != null) strokeRepository.deleteStroke(last)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Errore undo: ${e.message}")
            }
        }
    }

    fun redo() {
        val action = strokeManager.redo() ?: return
        viewModelScope.launch {
            try {
                when (action) {
                    is NotepadStrokeManager.UndoAction.Delete -> strokeRepository.deleteStroke(action.stroke)
                    is NotepadStrokeManager.UndoAction.Restore -> strokeRepository.insertStroke(action.stroke)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Errore redo: ${e.message}")
            }
        }
    }
}
