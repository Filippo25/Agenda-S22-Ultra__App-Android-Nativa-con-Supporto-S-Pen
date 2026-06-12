package com.agenda.ui.notepad

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import com.agenda.data.model.NotepadStrokeEntity
import com.agenda.data.model.StrokePoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.json.Json

@Composable
fun NotepadDrawingCanvas(
    scrollState: ScrollState,
    viewModel: NotepadDrawingViewModel,
    modifier: Modifier = Modifier
) {
    val currentPoints by viewModel.currentStrokePoints.collectAsState()
    val penColor by viewModel.penColor.collectAsState()
    val penThickness by viewModel.penThickness.collectAsState()

    var allStrokes by remember { mutableStateOf<List<NotepadStrokeEntity>>(emptyList()) }

    LaunchedEffect(Unit) {
        viewModel.getStrokesFlow().collectLatest { strokes ->
            allStrokes = strokes
        }
    }

    data class DecodedStroke(val path: Path, val color: Color, val width: Float)

    val decodedStrokes = remember(allStrokes) {
        allStrokes.mapNotNull { stroke ->
            try {
                val points = Json.decodeFromString<List<StrokePoint>>(stroke.pathData)
                if (points.size < 2) return@mapNotNull null
                val path = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                }
                DecodedStroke(path, Color(stroke.color), stroke.strokeWidth)
            } catch (_: Exception) { null }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationY = -scrollState.value.toFloat() }
    ) {
        for (s in decodedStrokes) {
            drawPath(s.path, s.color, style = Stroke(s.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (currentPoints.size >= 2) {
            val path = Path().apply {
                moveTo(currentPoints[0].x, currentPoints[0].y)
                for (i in 1 until currentPoints.size) lineTo(currentPoints[i].x, currentPoints[i].y)
            }
            drawPath(path, Color(penColor), style = Stroke(penThickness, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
