package com.agenda.widget

import androidx.compose.ui.graphics.Color
import com.agenda.ui.theme.TaskGreen
import com.agenda.ui.theme.TaskGreenDark
import com.agenda.ui.theme.TaskOrange
import com.agenda.ui.theme.TaskOrangeDark
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Helper condivisi tra i widget — funzioni pure, nessun composable.

// Mappa textColor (0-3) sulla tonalita' della palette task condivisa con l'app
// (ui/theme/Color.kt). 0 = colore neutro del tema → null.
internal fun taskTextHue(textColor: Int?, isDark: Boolean): Color? = when (textColor) {
    1 -> if (isDark) TaskGreenDark else TaskGreen
    2 -> if (isDark) TaskOrangeDark else TaskOrange
    3 -> if (isDark) TaskRedDark else TaskRed
    else -> null
}

// Header data dei widget piccolo e grande (es. "Gio 12 giu").
internal fun widgetDateHeader(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN))
        .replaceFirstChar { it.uppercase() }
