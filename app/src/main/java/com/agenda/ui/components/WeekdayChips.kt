package com.agenda.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.agenda.ui.theme.isAppDark
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Header 5-giorni centrato sul giorno selezionato.
 *
 * Stati per chip:
 *  - Oggi + Selezionato: sfondo primary pieno, testo bianco
 *  - Solo selezionato:   sfondo primary leggero, numero in primary bold
 *  - Solo oggi:          numero in rosso, pallino rosso sotto
 *  - Normale:            testo standard, nessun sfondo
 */
@Composable
fun WeekdayChips(
    selectedDate: LocalDate,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val locale = Locale.getDefault()
    val dayFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEE", locale)
    }
    val isDark = isAppDark()

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (offset in -2..2) {
            val date = selectedDate.plusDays(offset.toLong())
            val isSelected = offset == 0
            val isToday = date == today
            val dayAbbr = date.format(dayFormatter)
                .replaceFirstChar { it.uppercase(locale) }
                .take(3)

            val chipBg: Color
            val numberColor: Color
            val labelColor: Color
            val numberWeight: FontWeight

            when {
                isToday && isSelected -> {
                    chipBg = MaterialTheme.colorScheme.primary
                    numberColor = Color.White
                    labelColor = Color.White.copy(alpha = 0.75f)
                    numberWeight = FontWeight.Bold
                }
                isSelected -> {
                    chipBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    numberColor = MaterialTheme.colorScheme.primary
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    numberWeight = FontWeight.Bold
                }
                isToday -> {
                    chipBg = Color.Transparent
                    numberColor = if (isDark) TaskRedDark else TaskRed
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    numberWeight = FontWeight.SemiBold
                }
                else -> {
                    chipBg = Color.Transparent
                    numberColor = MaterialTheme.colorScheme.onSurface
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    numberWeight = FontWeight.Normal
                }
            }

            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(chipBg)
                    .clickable { onDaySelected(date) },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = dayAbbr,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = labelColor,
                        letterSpacing = 0.3.sp
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = date.dayOfMonth.toString(),
                        fontSize = 18.sp,
                        fontWeight = numberWeight,
                        color = numberColor
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    // Pallino rosso sotto il numero — solo quando oggi NON è selezionato
                    if (isToday && !isSelected) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (isDark) TaskRedDark else TaskRed)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}
