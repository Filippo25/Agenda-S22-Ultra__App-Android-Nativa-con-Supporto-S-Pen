package com.agenda.ui.theme

import androidx.compose.ui.graphics.Color

// ═══════════════════════════════════════════════════════════
// SUPERFICI — Tema chiaro (tinta blu-grigio — Apple-like)
// ═══════════════════════════════════════════════════════════
val LightBackground       = Color(0xFFF5F7FA)
val LightSurface          = Color(0xFFFFFFFF)
val LightOnBackground     = Color(0xFF1A1D24)
val LightOnSurface        = Color(0xFF1A1D24)
val LightSurfaceVariant   = Color(0xFFE9EDF6)
val LightOnSurfaceVariant = Color(0xFF4B5673)
val LightOutline          = Color(0xFFC8D0E2)

val LightPrimaryContainer   = Color(0xFFD6E8FF)
val LightOnPrimaryContainer = Color(0xFF00316B)

// ═══════════════════════════════════════════════════════════
// SUPERFICI — Tema scuro (palette navy — premium)
// ═══════════════════════════════════════════════════════════
val DarkBackground        = Color(0xFF0C0F16)
val DarkSurface           = Color(0xFF141922)
val DarkOnBackground      = Color(0xFFDBE3F4)
val DarkOnSurface         = Color(0xFFDBE3F4)
val DarkSurfaceVariant    = Color(0xFF1E2635)
val DarkOnSurfaceVariant  = Color(0xFF8A9BB8)
val DarkOutline           = Color(0xFF2D3C55)

val DarkPrimaryContainer   = Color(0xFF0F2A50)
val DarkOnPrimaryContainer = Color(0xFFAACAFF)

// ═══════════════════════════════════════════════════════════
// ACCENTI — Primary
// ═══════════════════════════════════════════════════════════
val AccentPrimary     = Color(0xFF2D7CF6)
val AccentPrimaryDark = Color(0xFF6AA8FF)

// ═══════════════════════════════════════════════════════════
// COLORI SEMANTICI
// ═══════════════════════════════════════════════════════════
val SuccessLight = Color(0xFF34C759)
val SuccessDark  = Color(0xFF30D158)
val WarningLight = Color(0xFFFF9500)
val WarningDark  = Color(0xFFFF9F0A)

// ═══════════════════════════════════════════════════════════
// COLORI TASK (0=Neutro, 1=Verde, 2=Arancione, 3=Rosso)
// Tonalità distinte dagli EventColors (verde #388E3C, arancio #F57C00)
// ═══════════════════════════════════════════════════════════
val TaskBlue     = Color(0xFF2196F3)   // legacy — non più usato in toolbar/row
val TaskBlueDark = Color(0xFF64B5F6)   // legacy
val TaskRed      = Color(0xFFE53935)   // riusato per festività chip + task rosso
val TaskRedDark  = Color(0xFFEF5350)
val TaskGreen    = Color(0xFF2E7D32)   // verde più scuro/saturo del verde eventi
val TaskGreenDark = Color(0xFF66BB6A)
val TaskOrange   = Color(0xFFEF6C00)   // arancio più caldo del arancio eventi
val TaskOrangeDark = Color(0xFFFFA726)

// Compleanno — arancio dedicato, separato dalla palette eventi (index 3 ora = Rosso)
val BirthdayOrange     = Color(0xFFF57C00)
val BirthdayOrangeDark = Color(0xFFFFB74D)

// ═══════════════════════════════════════════════════════════
// LINEA ROSSA E SEPARATORI
// ═══════════════════════════════════════════════════════════
val RedLine              = Color(0x40E53935)
val RedLineDark          = Color(0xA0EF5350)
val SeparatorLight       = Color(0x1A2D3C55)
val SeparatorDark        = Color(0x35DBE3F4)
val SeparatorStrongLight = Color(0x352D3C55)
val SeparatorStrongDark  = Color(0x55DBE3F4)

// Separatori fasce orarie — temizzati (mattina = blu, sera = ambra)
val SeparatorMorningLight = Color(0x553478F6)
val SeparatorMorningDark  = Color(0x555E9EFF)
val SeparatorEveningLight = Color(0x55D4831A)
val SeparatorEveningDark  = Color(0x55FFC14D)

// ═══════════════════════════════════════════════════════════
// COLORI TRATTO DISEGNO
// ═══════════════════════════════════════════════════════════
val StrokeBlack = Color(0xFF1A1A1A)
val StrokeBlue  = Color(0xFF1565C0)
val StrokeRed   = Color(0xFFC62828)
val StrokeGreen = Color(0xFF2E7D32)

// ═══════════════════════════════════════════════════════════
// BORDI TONALI BLU (coerenza widget ↔ app)
// ═══════════════════════════════════════════════════════════
val TonalBorderLight = Color(0x332D7CF6)   // primary @ ~20% alpha
val TonalBorderDark  = Color(0x556AA8FF)   // primary @ ~33% alpha

val GradientEndLight = Color(0xFFEAF1FB)   // blu-tinto leggerissimo
val GradientEndDark  = Color(0xFF101724)   // navy leggerissimo
