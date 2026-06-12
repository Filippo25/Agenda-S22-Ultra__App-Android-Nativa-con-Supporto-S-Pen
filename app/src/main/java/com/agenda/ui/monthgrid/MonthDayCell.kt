package com.agenda.ui.monthgrid

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agenda.data.recurrence.EventOccurrence
import com.agenda.ui.event.EventColors
import com.agenda.ui.theme.BirthdayOrange
import com.agenda.ui.theme.BirthdayOrangeDark
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import com.agenda.ui.theme.isAppDark
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun MonthDayCell(
    date: LocalDate,
    bucket: MonthDayBucket,
    currentMonth: YearMonth,
    selectedDate: LocalDate,
    cellHeight: Dp,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val isToday = date == today
    val isSelected = date == selectedDate
    val isCurrentMonth = YearMonth.from(date) == currentMonth

    val cellBaseBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val targetBg = when {
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else -> cellBaseBg
    }
    val cellBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 180),
        label = "cellBg"
    )

    val cellBorderColor = when {
        isSelected && !isToday -> MaterialTheme.colorScheme.primary
        isToday && !isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val cellBorderWidth = when {
        isSelected && !isToday -> 1.5.dp
        isToday && !isSelected -> 1.dp
        else -> 0.dp
    }

    Box(
        modifier = modifier
            .height(cellHeight)
            .padding(0.5.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(cellBg)
            .then(
                if (cellBorderWidth > 0.dp) Modifier.border(
                    width = cellBorderWidth,
                    color = cellBorderColor,
                    shape = RoundedCornerShape(8.dp)
                ) else Modifier
            )
            .alpha(if (isCurrentMonth) 1f else 0.32f)
            .clickable { onDayClick(date) }
    ) {
        Column(
            modifier = Modifier.padding(start = 2.dp, top = 2.dp, end = 2.dp, bottom = 1.dp)
        ) {
            DayNumberRow(
                date = date,
                isToday = isToday,
                isSelected = isSelected
            )

            if (isCurrentMonth) {
                EventChipsSection(
                    bucket = bucket,
                    cellHeight = cellHeight
                )
            }
        }
    }
}

@Composable
private fun DayNumberRow(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean
) {
    if (isToday && isSelected) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    } else {
        val numberColor = when {
            isToday -> MaterialTheme.colorScheme.primary
            isSelected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        }
        val numberWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.SemiBold
        Text(
            text = date.dayOfMonth.toString(),
            fontSize = 12.sp,
            fontWeight = numberWeight,
            color = numberColor
        )
    }
}

@Composable
private fun EventChipsSection(
    bucket: MonthDayBucket,
    cellHeight: Dp
) {
    val events = bucket.events

    // Ogni chip occupa ~12.5dp (11sp ≈ 12dp + 0.5dp spacer).
    // La riga numero giorno + padding fissi consumano ~18dp di budget verticale.
    val maxChips = maxOf(3, ((cellHeight.value - 18f) / 12.5f).toInt()).coerceAtMost(8)

    val ordered = events.sortedWith(
        compareBy(
            { !it.isHoliday },
            { it.event?.category != "BIRTHDAY" }
        )
    )
    val visibleEvents = ordered.take(maxChips)
    val overflow = (ordered.size - visibleEvents.size).coerceAtLeast(0)

    Spacer(Modifier.height(1.dp))
    Column(verticalArrangement = Arrangement.spacedBy(0.5.dp)) {
        visibleEvents.forEach { occ -> EventChip(occ) }
        if (overflow > 0) {
            Text(
                text = "+$overflow",
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                modifier = Modifier.padding(start = 2.dp, top = 0.dp)
            )
        }
    }
}

@Composable
private fun EventChip(occ: EventOccurrence) {
    val isDark = isAppDark()

    // Tutti i chip usano bg solido + testo bianco: massima leggibilità e coerenza visiva
    val (bgColor, textColor) = when {
        occ.isHoliday -> {
            (if (isDark) TaskRedDark else TaskRed) to Color.White
        }
        occ.event?.category == "BIRTHDAY" -> {
            (if (isDark) BirthdayOrangeDark else BirthdayOrange) to Color.White
        }
        occ.event == null || occ.event.color == 0 -> {
            MaterialTheme.colorScheme.primary to Color.White
        }
        else -> {
            EventColors.colorFor(occ.event.color, isDark = isDark) to Color.White
        }
    }

    val displayText = when {
        occ.isHoliday -> occ.holidayName ?: ""
        occ.event?.category == "BIRTHDAY" -> "🎂 ${occ.event.name}"
        else -> buildString {
            occ.event?.emoji?.let { append(it); append(" ") }
            append(occ.event?.name ?: "")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 2.dp, vertical = 0.dp)
    ) {
        Text(
            text = displayText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}
