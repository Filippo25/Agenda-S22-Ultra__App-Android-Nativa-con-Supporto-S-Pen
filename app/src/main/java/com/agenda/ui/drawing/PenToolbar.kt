package com.agenda.ui.drawing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.agenda.ui.theme.DialogShape
import com.agenda.ui.theme.StrokeBlack
import com.agenda.ui.theme.StrokeBlue
import com.agenda.ui.theme.StrokeRed
import com.agenda.ui.theme.appBackgroundBrush
import com.agenda.ui.theme.isAppDark
import com.agenda.ui.theme.tonalBorderColor

private const val THICKNESS_SMALL = 4f
private const val THICKNESS_LARGE = 12f

/**
 * Toolbar di disegno S Pen — flottante, appare quando la penna tocca lo schermo.
 *
 * Elementi: Penna | Gomma | ─ | 3 colori | ─ | 2 spessori | ─ | Undo | Redo
 */
@Composable
fun PenToolbar(
    currentColor: Int,
    currentThickness: Float,
    isEraserMode: Boolean,
    onColorChange: (Int) -> Unit,
    onThicknessChange: (Float) -> Unit,
    onEraserToggle: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isAppDark()
    val primaryStroke = if (isDark) Color.White else StrokeBlack
    val palette = listOf(primaryStroke, StrokeBlue, StrokeRed)

    Surface(
        modifier = modifier,
        shape = DialogShape,
        shadowElevation = 6.dp,
        color = Color.Transparent,
        border = BorderStroke(1.dp, tonalBorderColor())
    ) {
        Row(
            modifier = Modifier.background(appBackgroundBrush()).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Strumento Penna
            ToolIconButton(
                icon = Icons.Filled.Edit,
                contentDescription = "Penna",
                isActive = !isEraserMode,
                onClick = { if (isEraserMode) onEraserToggle() }
            )

            // Gomma Magica — icona vettoriale
            ToolIconButton(
                icon = Icons.Filled.AutoFixHigh,
                contentDescription = "Gomma magica",
                isActive = isEraserMode,
                onClick = { if (!isEraserMode) onEraserToggle() }
            )

            PenToolbarDivider()

            // Palette colori
            palette.forEach { color ->
                val argb = color.toArgb()
                val isSelected = currentColor == argb && !isEraserMode
                ColorButton(
                    color = color,
                    isSelected = isSelected,
                    onClick = {
                        if (isEraserMode) onEraserToggle()
                        onColorChange(argb)
                    }
                )
            }

            PenToolbarDivider()

            // Spessori
            ThicknessButton(
                innerSize = 8.dp,
                isSelected = currentThickness <= (THICKNESS_SMALL + THICKNESS_LARGE) / 2f,
                onClick = { onThicknessChange(THICKNESS_SMALL) }
            )
            ThicknessButton(
                innerSize = 16.dp,
                isSelected = currentThickness > (THICKNESS_SMALL + THICKNESS_LARGE) / 2f,
                onClick = { onThicknessChange(THICKNESS_LARGE) }
            )

            PenToolbarDivider()

            // Undo / Redo
            ToolIconButton(
                icon = Icons.AutoMirrored.Filled.Undo,
                contentDescription = "Annulla",
                isActive = false,
                onClick = onUndo
            )
            ToolIconButton(
                icon = Icons.AutoMirrored.Filled.Redo,
                contentDescription = "Ripristina",
                isActive = false,
                onClick = onRedo
            )
        }
    }
}
