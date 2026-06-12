package com.agenda.widget

import android.content.Context
import android.content.res.Configuration
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.agenda.MainActivity
import com.agenda.R
import com.agenda.data.db.AppDatabase
import com.agenda.data.holiday.HolidayProvider
import com.agenda.data.recurrence.EventOccurrence
import com.agenda.data.recurrence.RecurrenceEngine
import com.agenda.ui.event.EventColors
import com.agenda.ui.monthgrid.MonthDayBucket
import com.agenda.ui.theme.AccentPrimary
import com.agenda.ui.theme.AccentPrimaryDark
import com.agenda.ui.theme.BirthdayOrange
import com.agenda.ui.theme.BirthdayOrangeDark
import com.agenda.ui.theme.DarkOnSurface
import com.agenda.ui.theme.LightOnSurface
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CalBackground = ColorProvider(R.color.widget_background)

private data class ChipData(val text: String, val bgColor: ColorProvider)

class AgendaWidgetCalendar : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val ym = YearMonth.from(today)
        val firstOfMonth = ym.atDay(1)
        val gridStart = firstOfMonth.minusDays((firstOfMonth.dayOfWeek.value - 1).toLong())
        val gridEnd = gridStart.plusDays(41)

        val monthLabel = ym.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.ITALIAN))
            .replaceFirstChar { it.uppercase() }

        val isDark = (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        val db = AppDatabase.getInstance(context)

        val perDayEvents = mutableMapOf<LocalDate, MutableList<EventOccurrence>>()

        // Recurring events — single expansion pass over the full 42-day window
        db.eventDao().getAllTemplatesSync().forEach { tmpl ->
            RecurrenceEngine.expand(tmpl, gridStart, gridEnd).forEach { date ->
                perDayEvents.getOrPut(date) { mutableListOf() }
                    .add(EventOccurrence(event = tmpl, date = date, isVirtual = true, isHoliday = false))
            }
        }

        // Holidays (synchronous in-memory, inserted first so they appear first in events list)
        HolidayProvider.forRange(gridStart, gridEnd).forEach { (date, name) ->
            perDayEvents.getOrPut(date) { mutableListOf() }.add(
                0,
                EventOccurrence(event = null, date = date, isVirtual = false, isHoliday = true, holidayName = name)
            )
        }

        // Eventi singoli — una sola query sull'intera finestra di 42 giorni
        // (l'ORDER BY per time/createdAt della query preserva l'ordine per giorno)
        val isoFmt = DateTimeFormatter.ISO_LOCAL_DATE
        db.eventDao()
            .getSinglesInRangeSync(gridStart.format(isoFmt), gridEnd.format(isoFmt))
            .forEach { e ->
                val d = LocalDate.parse(e.dayDate, isoFmt)
                perDayEvents.getOrPut(d) { mutableListOf() }
                    .add(EventOccurrence(event = e, date = d, isVirtual = false, isHoliday = false))
            }

        val buckets: Map<LocalDate, MonthDayBucket> = perDayEvents.mapValues { (_, events) ->
            MonthDayBucket(events = events)
        }

        provideContent {
            GlanceTheme {
                CalendarWidgetContent(
                    monthLabel = monthLabel,
                    gridStart = gridStart,
                    currentYm = ym,
                    today = today,
                    buckets = buckets,
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
private fun CalendarWidgetContent(
    monthLabel: String,
    gridStart: LocalDate,
    currentYm: YearMonth,
    today: LocalDate,
    buckets: Map<LocalDate, MonthDayBucket>,
    isDark: Boolean
) {
    val weekdayLabelColor = ColorProvider(
        if (isDark) DarkOnSurface.copy(alpha = 0.50f) else LightOnSurface.copy(alpha = 0.50f)
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(CalBackground)
            .cornerRadius(24.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .clickable(actionStartActivity<MainActivity>()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Intestazione mese + anno
        Text(
            text = monthLabel,
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = GlanceTheme.colors.onSurface
            )
        )

        Box(modifier = GlanceModifier.fillMaxWidth().height(4.dp)) {}

        // Riga giorni settimana: L M M G V S D
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            listOf("L", "M", "M", "G", "V", "S", "D").forEach { label ->
                Box(
                    modifier = GlanceModifier.defaultWeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = weekdayLabelColor
                        )
                    )
                }
            }
        }

        Box(modifier = GlanceModifier.fillMaxWidth().height(2.dp)) {}

        // Griglia 6×7
        Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            for (row in 0 until 6) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0 until 7) {
                        val date = gridStart.plusDays((row * 7 + col).toLong())
                        val bucket = buckets[date] ?: MonthDayBucket()
                        DayCell(
                            date = date,
                            bucket = bucket,
                            isCurrentMonth = YearMonth.from(date) == currentYm,
                            isToday = date == today,
                            isDark = isDark,
                            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    bucket: MonthDayBucket,
    isCurrentMonth: Boolean,
    isToday: Boolean,
    isDark: Boolean,
    modifier: GlanceModifier
) {
    val numberColor: ColorProvider = when {
        !isCurrentMonth -> ColorProvider(
            if (isDark) DarkOnSurface.copy(alpha = 0.28f) else LightOnSurface.copy(alpha = 0.28f)
        )
        isToday -> GlanceTheme.colors.primary
        else -> GlanceTheme.colors.onSurface
    }
    val numberWeight = if (isToday) FontWeight.Bold else FontWeight.Medium

    val innerModifier = if (isToday) {
        val todayBg = ColorProvider(
            if (isDark) AccentPrimaryDark.copy(alpha = 0.22f) else AccentPrimary.copy(alpha = 0.15f)
        )
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(5.dp)
            .background(todayBg)
            .padding(start = 2.dp, top = 1.dp, end = 2.dp, bottom = 1.dp)
    } else {
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(5.dp)
            .padding(start = 2.dp, top = 1.dp, end = 2.dp, bottom = 1.dp)
    }

    Box(modifier = modifier.padding(1.dp)) {
        Column(
            modifier = innerModifier,
            horizontalAlignment = Alignment.Start
        ) {
            // Numero del giorno
            Text(
                text = date.dayOfMonth.toString(),
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = numberWeight,
                    color = numberColor
                )
            )

            // Chip eventi/task (solo per mese corrente)
            if (isCurrentMonth) {
                val chips = buildChips(bucket, isDark)
                if (chips.isNotEmpty()) {
                    val maxVisible = 2
                    val visible = chips.take(maxVisible)
                    val overflow = chips.size - visible.size

                    Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp)) {}
                    visible.forEachIndexed { i, chip ->
                        if (i > 0) Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp)) {}
                        CellChip(chip)
                    }
                    if (overflow > 0) {
                        Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp)) {}
                        Text(
                            text = "+$overflow",
                            style = TextStyle(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = GlanceTheme.colors.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CellChip(chip: ChipData) {
    val context = LocalContext.current
    val rv = RemoteViews(context.packageName, R.layout.widget_chip_text).apply {
        setTextViewText(R.id.chip_text, chip.text)
    }
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(3.dp)
            .background(chip.bgColor)
            .padding(horizontal = 2.dp, vertical = 0.dp)
    ) {
        AndroidRemoteViews(remoteViews = rv)
    }
}

private fun buildChips(bucket: MonthDayBucket, isDark: Boolean): List<ChipData> {
    val out = mutableListOf<ChipData>()

    // Ordine fisso: festività → compleanno → eventi normali
    bucket.events.forEach { occ ->
        when {
            occ.isHoliday -> out += ChipData(
                text = occ.holidayName ?: "",
                bgColor = ColorProvider(if (isDark) TaskRedDark else TaskRed)
            )
            occ.event?.category == "BIRTHDAY" -> out += ChipData(
                text = "🎂 ${occ.event.name}",
                bgColor = ColorProvider(if (isDark) BirthdayOrangeDark else BirthdayOrange)
            )
            occ.event != null -> {
                val text = buildString {
                    occ.event.emoji?.let { append(it); append(" ") }
                    append(occ.event.name)
                }.trim()
                val bg = if (occ.event.color > 0) {
                    ColorProvider(EventColors.colorFor(occ.event.color, isDark))
                } else {
                    ColorProvider(if (isDark) AccentPrimaryDark else AccentPrimary)
                }
                out += ChipData(text = text, bgColor = bg)
            }
        }
    }

    return out
}
