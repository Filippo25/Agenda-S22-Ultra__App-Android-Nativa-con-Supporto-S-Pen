package com.agenda.ui.monthgrid

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.agenda.ui.theme.appBackgroundBrush
import com.agenda.ui.theme.tonalBorderColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged

private const val PAGER_PAGE_COUNT = 2400
private const val PAGER_INITIAL_PAGE = 1200

@Composable
fun MonthGridScreen(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    viewModel: MonthCalendarViewModel = hiltViewModel()
) {
    BackHandler { onDismiss() }

    val currentMonth by viewModel.currentMonth.collectAsState()
    val buckets by viewModel.buckets.collectAsState()

    var showMonthYearPicker by rememberSaveable { mutableStateOf(false) }

    val pagerState = rememberPagerState(initialPage = PAGER_INITIAL_PAGE) { PAGER_PAGE_COUNT }

    // Swipe utente → ViewModel
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                val ym = YearMonth.now().plusMonths((page - PAGER_INITIAL_PAGE).toLong())
                viewModel.navigateTo(ym)
            }
    }

    // ViewModel → pager
    LaunchedEffect(currentMonth) {
        val targetPage = PAGER_INITIAL_PAGE +
            YearMonth.now().until(currentMonth, java.time.temporal.ChronoUnit.MONTHS).toInt()
        if (targetPage != pagerState.currentPage && targetPage in 0 until PAGER_PAGE_COUNT) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackgroundBrush())
            .statusBarsPadding()
    ) {
        // ── Header (riga 1) ──────────────────────────────────────────────────
        TopHeaderRow(
            currentMonth = currentMonth,
            isOnCurrentMonth = currentMonth == YearMonth.now(),
            onClose = onDismiss,
            onPrevMonth = { viewModel.navigateTo(currentMonth.minusMonths(1)) },
            onNextMonth = { viewModel.navigateTo(currentMonth.plusMonths(1)) },
            onTitleClick = { showMonthYearPicker = true },
            onToday = { viewModel.jumpToToday() }
        )

        HorizontalDivider(color = tonalBorderColor(), thickness = 1.dp)

        // ── Intestazione giorni settimana (riga 2) ───────────────────────────
        WeekdayHeader()

        HorizontalDivider(color = tonalBorderColor(), thickness = 1.dp)

        // ── Grid mensile via pager ───────────────────────────────────────────
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            val ym = YearMonth.now().plusMonths((page - PAGER_INITIAL_PAGE).toLong())
            MonthGrid(
                yearMonth = ym,
                buckets = buckets,
                selectedDate = selectedDate,
                onDayClick = { date -> onDateSelected(date) }
            )
        }
    }

    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            initial = currentMonth,
            onConfirm = { viewModel.navigateToYearMonth(it) },
            onDismiss = { showMonthYearPicker = false }
        )
    }
}

@Composable
private fun TopHeaderRow(
    currentMonth: YearMonth,
    isOnCurrentMonth: Boolean,
    onClose: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onTitleClick: () -> Unit,
    onToday: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Chiudi (sinistra) — circolare con bg surfaceVariant
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Chiudi",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        // Centro: ‹ Mese Anno ›  (tappabile sul titolo per aprire picker)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevMonth,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Mese precedente",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTitleClick() }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${currentMonth.monthName()} ${currentMonth.year}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Mese successivo",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Destra: chip "Oggi" (visibile solo se non sul mese corrente)
        Box(modifier = Modifier.width(64.dp), contentAlignment = Alignment.Center) {
            if (!isOnCurrentMonth) {
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .clickable { onToday() }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Oggi",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeader() {
    val weekdays = listOf("LUN", "MAR", "MER", "GIO", "VEN", "SAB", "DOM")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        weekdays.forEachIndexed { i, name ->
            val isWeekend = i >= 5
            Text(
                text = name,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = if (isWeekend)
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                else
                    MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MonthGrid(
    yearMonth: YearMonth,
    buckets: Map<LocalDate, MonthDayBucket>,
    selectedDate: LocalDate,
    onDayClick: (LocalDate) -> Unit
) {
    val firstDayOfMonth = yearMonth.atDay(1)
    val gridStartOffset = (firstDayOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val gridStart = firstDayOfMonth.minusDays(gridStartOffset.toLong())
    val gridDays = remember(yearMonth) {
        (0 until 42).map { gridStart.plusDays(it.toLong()) }
    }
    val emptyBucket = remember { MonthDayBucket() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        val cellHeight = maxHeight / 6
        Column {
            gridDays.chunked(7).forEach { week ->
                Row(modifier = Modifier.height(cellHeight).fillMaxWidth()) {
                    week.forEach { date ->
                        MonthDayCell(
                            date = date,
                            bucket = buckets[date] ?: emptyBucket,
                            currentMonth = yearMonth,
                            selectedDate = selectedDate,
                            cellHeight = cellHeight,
                            onDayClick = onDayClick,
                            modifier = Modifier.weight(1f).height(cellHeight)
                        )
                    }
                }
            }
        }
    }
}

private fun YearMonth.monthName(): String =
    month.getDisplayName(TextStyle.FULL, Locale.ITALIAN).replaceFirstChar { it.uppercase() }
