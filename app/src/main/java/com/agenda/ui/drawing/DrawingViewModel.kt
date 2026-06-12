package com.agenda.ui.drawing

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenda.data.model.DrawingStrokeEntity
import com.agenda.data.model.StrokePoint
import com.agenda.data.repository.DrawingRepository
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

private const val TAG = "DrawingViewModel"

@HiltViewModel
class DrawingViewModel @Inject constructor(
    private val drawingRepository: DrawingRepository
) : ViewModel() {

    private val strokeManager = StrokeManager()

    // Buffer mutabile per il tratto in corso — evita O(n²) di allocazioni
    // rispetto a `list + element` che copia l'intera lista ad ogni punto
    private val pointBuffer = ArrayList<StrokePoint>(512)

    // StateFlow esposto all'UI per il rendering del tratto corrente
    private val _currentStrokePoints = MutableStateFlow<List<StrokePoint>>(emptyList())
    val currentStrokePoints: StateFlow<List<StrokePoint>> = _currentStrokePoints

    // Impostazioni penna
    private val _penColor = MutableStateFlow(StrokeBlack.toArgb())
    val penColor: StateFlow<Int> = _penColor

    private val _penThickness = MutableStateFlow(4f)
    val penThickness: StateFlow<Float> = _penThickness

    private val _isEraserMode = MutableStateFlow(false)
    val isEraserMode: StateFlow<Boolean> = _isEraserMode

    private val _showToolbar = MutableStateFlow(false)
    val showToolbar: StateFlow<Boolean> = _showToolbar

    // Job singolo per la gomma: cancella quello precedente prima di lanciarne uno nuovo,
    // evitando che N coroutine concorrenti leggano lo stesso snapshot DB e cancellino
    // lo stesso stroke più volte (corruzione stack undo)
    private var eraseJob: Job? = null

    private var lastDateStr: String = ""

    fun getStrokesFlow(dateStr: String): Flow<List<DrawingStrokeEntity>> =
        drawingRepository.getStrokesForDay(dateStr)

    // Aggiorna colore default in base al tema
    fun updateDefaultColor(isDarkTheme: Boolean) {
        val currentColor = _penColor.value
        val black = StrokeBlack.toArgb()
        val white = Color.White.toArgb()
        if (currentColor == black || currentColor == white) {
            _penColor.value = if (isDarkTheme) white else black
        }
    }

    fun startStroke(x: Float, y: Float) {
        _showToolbar.value = true
        pointBuffer.clear()
        pointBuffer.add(StrokePoint(x, y))
        _currentStrokePoints.value = listOf(StrokePoint(x, y))
    }

    // O(1) append al buffer, poi copia lineare per notificare l'UI
    fun addPoint(x: Float, y: Float) {
        pointBuffer.add(StrokePoint(x, y))
        _currentStrokePoints.value = pointBuffer.toList()
    }

    fun finishStroke(dateStr: String) {
        val points = pointBuffer.toList()  // Snapshot immutabile
        pointBuffer.clear()
        _currentStrokePoints.value = emptyList()

        if (points.size < 2) return

        lastDateStr = dateStr
        viewModelScope.launch {
            try {
                val entity = DrawingStrokeEntity(
                    dayDate = dateStr,
                    pathData = Json.encodeToString(points),
                    color = _penColor.value,
                    strokeWidth = _penThickness.value,
                    orderIndex = drawingRepository.getNextOrderIndex(dateStr)
                )
                val id = drawingRepository.insertStroke(entity)
                strokeManager.recordStroke(entity.copy(id = id))
            } catch (e: Exception) {
                Log.e(TAG, "Errore salvataggio tratto: ${e.message}")
            }
        }
    }

    fun eraseStrokeAt(x: Float, y: Float, dateStr: String) {
        val threshold = 20f
        lastDateStr = dateStr

        // Cancella il job precedente: se la S Pen si muove a 120Hz, non lanciare
        // 120 coroutine al secondo che leggono tutte lo stesso snapshot DB
        eraseJob?.cancel()
        eraseJob = viewModelScope.launch {
            try {
                val strokes = drawingRepository.getStrokesForDayOnce(dateStr)
                for (stroke in strokes) {
                    val points = try {
                        Json.decodeFromString<List<StrokePoint>>(stroke.pathData)
                    } catch (_: Exception) { continue }

                    for (point in points) {
                        val dx = point.x - x
                        val dy = point.y - y
                        if (dx * dx + dy * dy < threshold * threshold) {
                            drawingRepository.deleteStroke(stroke)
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

    fun undo(dateStr: String? = null) {
        viewModelScope.launch {
            try {
                val action = strokeManager.undo()
                if (action != null) {
                    when (action) {
                        is StrokeManager.UndoAction.Delete -> drawingRepository.deleteStroke(action.stroke)
                        is StrokeManager.UndoAction.Restore -> drawingRepository.insertStroke(action.stroke)
                    }
                } else {
                    // Fallback DB: lo stack in-memory è vuoto (es. dopo riavvio app).
                    // Cancella l'ultimo tratto disegnato per il giorno corrente, se esiste.
                    val target = dateStr ?: lastDateStr.takeIf { it.isNotEmpty() } ?: return@launch
                    val last = drawingRepository.getLastStrokeForDay(target)
                    if (last != null) drawingRepository.deleteStroke(last)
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
                    is StrokeManager.UndoAction.Delete -> drawingRepository.deleteStroke(action.stroke)
                    is StrokeManager.UndoAction.Restore -> drawingRepository.insertStroke(action.stroke)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Errore redo: ${e.message}")
            }
        }
    }
}
