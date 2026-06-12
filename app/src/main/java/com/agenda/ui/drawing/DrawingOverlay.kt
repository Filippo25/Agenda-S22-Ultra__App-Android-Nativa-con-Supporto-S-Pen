package com.agenda.ui.drawing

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
import com.agenda.data.model.DrawingStrokeEntity
import com.agenda.data.model.StrokePoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Canvas di rendering per i tratti S Pen.
 * NESSUN pointer handling — l'intercettazione stylus avviene nel parent (DayViewScreen).
 * Questo composable si limita a disegnare i tratti salvati e il tratto corrente.
 *
 * Ottimizzazioni:
 * - graphicsLayer per translationY: lo scroll non invalida il Canvas, solo trasla in GPU.
 * - Cache dei Path decodificati da JSON: niente parse ad ogni ridisegno.
 * - Niente reset di pageStrokes su cambio dateStr: evita flicker su swipe giorno.
 */
@Composable
fun DrawingCanvas(
    date: LocalDate,
    scrollState: ScrollState,
    viewModel: DrawingViewModel,
    modifier: Modifier = Modifier
) {
    val currentPoints by viewModel.currentStrokePoints.collectAsState()
    val penColor by viewModel.penColor.collectAsState()
    val penThickness by viewModel.penThickness.collectAsState()

    val dateStr = remember(date) { date.format(DateTimeFormatter.ISO_LOCAL_DATE) }

    // NON usare remember(dateStr): mantieni l'ultimo valore finche' il nuovo arriva
    // dal Flow Room. Previene il flash di emptyList al cambio giorno.
    var pageStrokes by remember { mutableStateOf<List<DrawingStrokeEntity>>(emptyList()) }

    LaunchedEffect(dateStr) {
        viewModel.getStrokesFlow(dateStr).collectLatest { strokes ->
            pageStrokes = strokes
        }
    }

    // Decodifica JSON + costruzione Path una sola volta per set di tratti.
    // Si re-calcola solo quando pageStrokes cambia, non ad ogni scroll.
    data class DecodedStroke(val path: Path, val color: Color, val width: Float)

    val decodedStrokes = remember(pageStrokes) {
        pageStrokes.mapNotNull { stroke ->
            try {
                val points = Json.decodeFromString<List<StrokePoint>>(stroke.pathData)
                if (points.size < 2) return@mapNotNull null
                val path = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                DecodedStroke(path, Color(stroke.color), stroke.strokeWidth)
            } catch (_: Exception) {
                null
            }
        }
    }

    // graphicsLayer { translationY = -scroll } sposta il contenuto via GPU senza
    // invalidare il Canvas ad ogni pixel di scroll.
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = -scrollState.value.toFloat()
            }
    ) {
        // Disegna tratti salvati per questa pagina (Path gia' costruiti)
        for (s in decodedStrokes) {
            drawPath(
                path = s.path,
                color = s.color,
                style = Stroke(
                    width = s.width,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // Tratto corrente (in progress) — costruito al volo, pochi punti
        if (currentPoints.size >= 2) {
            val path = Path().apply {
                moveTo(currentPoints[0].x, currentPoints[0].y)
                for (i in 1 until currentPoints.size) {
                    lineTo(currentPoints[i].x, currentPoints[i].y)
                }
            }
            drawPath(
                path = path,
                color = Color(penColor),
                style = Stroke(
                    width = penThickness,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
