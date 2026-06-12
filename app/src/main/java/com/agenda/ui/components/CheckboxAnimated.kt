package com.agenda.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun CheckboxAnimated(
    isCompleted: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    enabled: Boolean = true
) {
    val checkProgress by animateFloatAsState(
        targetValue = if (isCompleted) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkAnim"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline

    Canvas(
        modifier = modifier
            .size(size)
            .then(if (enabled) Modifier.clickable { onToggle() } else Modifier)
    ) {
        val strokeWidth = 2.dp.toPx()
        val cornerRadius = 5.dp.toPx()
        val inset = strokeWidth / 2

        // Bordo con colore che transisce da outline a primary
        val borderColor = if (checkProgress > 0f) {
            androidx.compose.ui.graphics.lerp(outlineColor, primaryColor, checkProgress)
        } else {
            outlineColor
        }

        drawRoundRect(
            color = borderColor,
            topLeft = Offset(inset, inset),
            size = Size(this.size.width - strokeWidth, this.size.height - strokeWidth),
            cornerRadius = CornerRadius(cornerRadius),
            style = Stroke(width = strokeWidth)
        )

        // Fill animato
        if (checkProgress > 0f) {
            drawRoundRect(
                color = primaryColor.copy(alpha = checkProgress * 0.12f),
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - strokeWidth, this.size.height - strokeWidth),
                cornerRadius = CornerRadius(cornerRadius)
            )
        }

        // Segno di spunta in due segmenti
        if (checkProgress > 0f) {
            val w = this.size.width
            val h = this.size.height
            val startX = w * 0.22f
            val startY = h * 0.50f
            val midX   = w * 0.42f
            val midY   = h * 0.70f
            val endX   = w * 0.78f
            val endY   = h * 0.28f

            val p1 = (checkProgress * 2f).coerceAtMost(1f)
            val p2 = ((checkProgress - 0.5f) * 2f).coerceAtLeast(0f)

            if (p1 > 0f) {
                drawLine(
                    color = primaryColor,
                    start = Offset(startX, startY),
                    end = Offset(startX + (midX - startX) * p1, startY + (midY - startY) * p1),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }
            if (p2 > 0f) {
                drawLine(
                    color = primaryColor,
                    start = Offset(midX, midY),
                    end = Offset(midX + (endX - midX) * p2, midY + (endY - midY) * p2),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
