package com.agenda.ui.dayview

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agenda.data.recurrence.EventOccurrence
import com.agenda.ui.event.EventColors
import com.agenda.ui.theme.BirthdayOrange
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import com.agenda.ui.theme.isAppDark
import com.agenda.ui.theme.tonalBorderColor
import java.time.MonthDay

@Composable
fun EventSection(
    occurrences: List<EventOccurrence>,
    onEmptyRowClick: () -> Unit,
    onEventClick: (EventOccurrence) -> Unit,
    onSkipOccurrence: (EventOccurrence) -> Unit,
    onDeleteEvent: (EventOccurrence) -> Unit
) {
    var skipTarget by remember { mutableStateOf<EventOccurrence?>(null) }
    var deleteTarget by remember { mutableStateOf<EventOccurrence?>(null) }

    Text(
        text = "EVENTI",
        style = MaterialTheme.typography.labelSmall,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 50.dp, top = 6.dp, bottom = 2.dp)
    )

    occurrences.forEach { occ ->
        EventRow(
            occ = occ,
            onTap = { if (!occ.isHoliday) onEventClick(occ) },
            onLongPress = {
                if (!occ.isHoliday) {
                    if (occ.isVirtual) skipTarget = occ else deleteTarget = occ
                }
            }
        )
    }

    EmptyEventRow(onClick = onEmptyRowClick)

    skipTarget?.let { occ ->
        AlertDialog(
            onDismissRequest = { skipTarget = null },
            title = { Text("Salta occorrenza") },
            text = { Text("Vuoi saltare questa singola occorrenza dell'evento?") },
            confirmButton = {
                TextButton(onClick = { onSkipOccurrence(occ); skipTarget = null }) { Text("Salta") }
            },
            dismissButton = {
                TextButton(onClick = { skipTarget = null }) { Text("Annulla") }
            }
        )
    }

    deleteTarget?.let { occ ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Elimina evento") },
            text = { Text("Eliminare '${occ.event?.name}'?") },
            confirmButton = {
                TextButton(onClick = { onDeleteEvent(occ); deleteTarget = null }) { Text("Elimina") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Annulla") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EventRow(
    occ: EventOccurrence,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val isDark = isAppDark()

    val rowBg: Color = when {
        occ.isHoliday -> if (isDark) TaskRedDark else TaskRed
        occ.event?.category == "BIRTHDAY" -> BirthdayOrange
        else -> when (occ.event?.color ?: 0) {
            0 -> MaterialTheme.colorScheme.primary
            else -> EventColors.colorFor(occ.event?.color ?: 0, isDark = isDark)
        }
    }

    val displayText = buildEventDisplayText(occ)
    val timeText = occ.event?.time ?: ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .border(width = 1.dp, color = tonalBorderColor(), shape = RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(14.dp))
        Text(
            text = displayText,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            textAlign = TextAlign.Start,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(6f)
        )
        if (timeText.isNotEmpty()) {
            Text(
                text = timeText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.80f),
                modifier = Modifier
                    .weight(2f)
                    .padding(end = 12.dp),
                textAlign = TextAlign.End,
                maxLines = 1
            )
        } else {
            Spacer(Modifier.weight(2f))
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
fun EmptyEventRow(onClick: () -> Unit) {
    val isDark = isAppDark()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.08f else 0.06f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.35f else 0.28f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+  Aggiungi evento",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
            textAlign = TextAlign.Center
        )
    }
}

private fun buildEventDisplayText(occ: EventOccurrence): String = when {
    occ.isHoliday -> occ.holidayName ?: ""
    occ.event?.category == "BIRTHDAY" && occ.event.birthYear != null -> {
        val anchor = java.time.LocalDate.parse(occ.event.dayDate)
        val anchorMD = MonthDay.of(anchor.month, anchor.dayOfMonth)
        val occMD = MonthDay.of(occ.date.month, occ.date.dayOfMonth)
        val baseAge = occ.date.year - occ.event.birthYear
        val age = if (occMD < anchorMD) baseAge - 1 else baseAge
        "🎂 ${occ.event.name} $age"
    }
    occ.event?.category == "BIRTHDAY" -> "🎂 ${occ.event?.name ?: ""}"
    else -> buildString {
        occ.event?.emoji?.let { append(it); append(" ") }
        append(occ.event?.name ?: "")
    }
}
