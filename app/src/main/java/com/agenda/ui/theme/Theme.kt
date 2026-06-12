package com.agenda.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary                = AccentPrimaryDark,
    onPrimary              = Color.White,
    primaryContainer       = DarkPrimaryContainer,
    onPrimaryContainer     = DarkOnPrimaryContainer,
    secondary              = AccentPrimaryDark,
    onSecondary            = Color.White,
    background             = DarkBackground,
    onBackground           = DarkOnBackground,
    surface                = DarkSurface,
    onSurface              = DarkOnSurface,
    surfaceVariant         = DarkSurfaceVariant,
    onSurfaceVariant       = DarkOnSurfaceVariant,
    outline                = DarkOutline,
    surfaceContainer       = DarkSurfaceVariant,
    surfaceContainerHigh   = Color(0xFF232D40),
    surfaceContainerLow    = DarkSurface,
    surfaceContainerHighest = Color(0xFF28364C)
)

private val LightColorScheme = lightColorScheme(
    primary                = AccentPrimary,
    onPrimary              = Color.White,
    primaryContainer       = LightPrimaryContainer,
    onPrimaryContainer     = LightOnPrimaryContainer,
    secondary              = AccentPrimary,
    onSecondary            = Color.White,
    background             = LightBackground,
    onBackground           = LightOnBackground,
    surface                = LightSurface,
    onSurface              = LightOnSurface,
    surfaceVariant         = LightSurfaceVariant,
    onSurfaceVariant       = LightOnSurfaceVariant,
    outline                = LightOutline,
    surfaceContainer       = LightSurfaceVariant,
    surfaceContainerHigh   = Color(0xFFE2E7F3),
    surfaceContainerLow    = Color(0xFFF0F3FA),
    surfaceContainerHighest = Color(0xFFD8DEEF)
)

// themeMode: 0=sistema, 1=chiaro, 2=scuro
@Composable
fun AgendaTheme(
    themeMode: Int = 0,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AgendaTypography,
        shapes = AgendaShapes,
        content = content
    )
}
