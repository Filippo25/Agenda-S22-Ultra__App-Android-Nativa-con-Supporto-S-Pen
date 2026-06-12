package com.agenda.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@Composable
fun isAppDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

// Gradiente identico al widget_background.xml (light) e alla variante night.
// Non usare dietro liste di task (solo su superfici sopraelevate: dialog, sheet, toolbar, header).
@Composable
fun appBackgroundBrush(): Brush {
    val dark = isAppDark()
    return Brush.linearGradient(
        colors = if (dark)
            listOf(Color(0xFF0C0F16), Color(0xFF101724), Color(0xFF152038))
        else
            listOf(Color(0xFFFFFFFF), Color(0xFFFAFCFF), Color(0xFFE9EDF6)),
        start = Offset(0f, 0f),
        end   = Offset.Infinite
    )
}

@Composable
fun tonalBorderColor(): Color =
    if (isAppDark()) TonalBorderDark else TonalBorderLight
