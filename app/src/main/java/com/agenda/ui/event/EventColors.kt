package com.agenda.ui.event

import androidx.compose.ui.graphics.Color

object EventColors {
    private val light = mapOf(
        0 to Color(0xFF455A64),   // Neutro — Blue Grey 700
        1 to Color(0xFF2E7D32),   // Verde — Green 800
        2 to Color(0xFFE65100),   // Arancione — Deep Orange 900
        3 to Color(0xFFC62828)    // Rosso — Red 900
    )
    private val dark = mapOf(
        0 to Color(0xFF546E7A),   // Neutro — Blue Grey 600
        1 to Color(0xFF388E3C),   // Verde — Green 700
        2 to Color(0xFFD84315),   // Arancione — Deep Orange 800
        3 to Color(0xFFD32F2F)    // Rosso — Red 700
    )

    fun colorFor(index: Int, isDark: Boolean): Color =
        (if (isDark) dark else light)[index] ?: (if (isDark) Color.White else Color.Black)
}
