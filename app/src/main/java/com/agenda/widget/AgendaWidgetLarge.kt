package com.agenda.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.agenda.MainActivity
import com.agenda.R
import com.agenda.data.db.AppDatabase
import com.agenda.data.model.TaskEntity
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Riusa i token cromatici del widget piccolo (values/colors_widget.xml + values-night/)
private val LgBackground = ColorProvider(R.color.widget_background)
private val LgRedLine    = ColorProvider(R.color.widget_row_red_line)
private val LgMorningSep = ColorProvider(R.color.widget_separator_morning)
private val LgEveningSep = ColorProvider(R.color.widget_separator_evening)
private val LgFaintLine  = ColorProvider(R.color.widget_row_separator)

// ─────────────────────────────────────────────────────────────────────
// Elementi eterogenei per la timeline completa (righe vuote incluse)
// ─────────────────────────────────────────────────────────────────────

private sealed interface LargeItem {
    /** task == null → riga vuota (nessuna task salvata in quel rowIndex) */
    data class Row(val task: TaskEntity?, val rowIndex: Int) : LargeItem
    data object MorningSep : LargeItem
    data object EveningSep : LargeItem
}

// ─────────────────────────────────────────────────────────────────────
// Costruzione timeline completa — replica esatta del ciclo in DayContent.kt:
//   for (rowIndex in 0 until totalRows) { ... }
// Tutte le righe vengono emesse, incluse quelle prive di task.
// ─────────────────────────────────────────────────────────────────────

private fun buildFullTimeline(
    tasks: List<TaskEntity>,
    separatorInterval: Int,
    extraRows: Int
): List<LargeItem> {
    val taskMap   = tasks.associateBy { it.orderIndex }
    val totalRows = separatorInterval * 3 + extraRows
    val sep1      = separatorInterval
    val sep2      = separatorInterval * 2
    return buildList {
        for (i in 0 until totalRows) {
            if (i == sep1) add(LargeItem.MorningSep)
            if (i == sep2) add(LargeItem.EveningSep)
            add(LargeItem.Row(task = taskMap[i], rowIndex = i))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────
// Widget grande 4×5 — timeline completa con header prominente
// ─────────────────────────────────────────────────────────────────────

class AgendaWidgetLarge : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today             = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val db                = AppDatabase.getInstance(context)
        val tasks             = db.taskDao().getTasksForDaySync(today).sortedBy { it.orderIndex }
        val settings          = context.widgetEntryPoint().settingsDataStore()
        val separatorInterval = settings.separatorInterval.first()
        val extraRows         = settings.extraRows.first()

        val items      = buildFullTimeline(tasks, separatorInterval, extraRows)
        val dateHeader = widgetDateHeader(LocalDate.now())
        val isDark = (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        provideContent {
            GlanceTheme {
                LargeWidgetContent(dateHeader = dateHeader, items = items, isDark = isDark)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────
// Composable radice
// ─────────────────────────────────────────────────────────────────────

@Composable
private fun LargeWidgetContent(
    dateHeader: String,
    items: List<LargeItem>,
    isDark: Boolean
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(LgBackground)
            .cornerRadius(24.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        // Header minimal — identico al widget piccolo
        Text(
            text = dateHeader,
            style = TextStyle(
                fontSize   = 12.sp,
                fontWeight = FontWeight.Medium,
                color      = GlanceTheme.colors.onSurfaceVariant
            )
        )

        // Timeline scorrevole con tutte le righe (vuote e piene)
        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
            items(
                items  = items,
                itemId = { item ->
                    when (item) {
                        is LargeItem.MorningSep -> -1L
                        is LargeItem.EveningSep -> -2L
                        is LargeItem.Row        -> item.rowIndex.toLong()
                    }
                }
            ) { item ->
                when (item) {
                    is LargeItem.MorningSep -> LgMorningDivider()
                    is LargeItem.EveningSep -> LgEveningDivider()
                    is LargeItem.Row        -> Column {
                        LgHorizontalDivider()
                        LgTimelineRow(task = item.task, isDark = isDark)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────
// Riga timeline — mirror di WidgetTaskRow in AgendaWidget.kt
// Layout: [44dp orario] [2dp linea rossa] [8dp spazio] [emoji?] [testo o vuoto]
// task == null → riga vuota: mostra solo linea rossa senza testo
// ─────────────────────────────────────────────────────────────────────

@Composable
private fun LgTimelineRow(task: TaskEntity?, isDark: Boolean) {
    val completed  = task?.isCompleted == true
    val hasText    = task?.text?.isNotBlank() == true
    val textHue: Color? = taskTextHue(task?.textColor, isDark)
    val textColor: ColorProvider = when {
        textHue == null && completed -> ColorProvider(
            (if (isDark) Color.White else Color.Black).copy(alpha = 0.5f)
        )
        textHue != null && completed -> ColorProvider(textHue.copy(alpha = 0.5f))
        textHue != null              -> ColorProvider(textHue)
        else                         -> GlanceTheme.colors.onSurface
    }
    val decoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
    val textStyle  = TextStyle(
        fontSize       = 15.sp,
        fontWeight     = FontWeight.Bold,
        color          = textColor,
        textDecoration = decoration
    )

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(34.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1) Zona orario — 44dp (mostra reminderTime se presente)
        Text(
            text     = task?.reminderTime?.takeIf { it.isNotBlank() } ?: "",
            style    = TextStyle(
                fontSize   = 11.sp,
                fontWeight = FontWeight.Medium,
                color      = GlanceTheme.colors.onSurfaceVariant
            ),
            maxLines = 1,
            modifier = GlanceModifier.width(44.dp)
        )
        // 2) Linea rossa verticale — 2dp × altezza intera riga
        Box(modifier = GlanceModifier.width(2.dp).fillMaxHeight().background(LgRedLine)) {}
        // 3) Spazio fisso dopo la linea — 8dp
        Box(modifier = GlanceModifier.width(8.dp).fillMaxHeight()) {}
        // 4) Contenuto: emoji + testo se riga piena, altrimenti spazio vuoto
        if (hasText) {
            if (!task!!.emoji.isNullOrBlank()) {
                Text(
                    text     = task.emoji,
                    style    = textStyle,
                    maxLines = 1,
                    modifier = GlanceModifier.padding(end = 4.dp)
                )
            }
            Text(
                text     = task.text.trim(),
                style    = textStyle,
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
        } else {
            Box(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {}
        }
    }
}

// ─────────────────────────────────────────────────────────────────────
// Separatori fasce orarie — mirror di DayContent.kt
// ─────────────────────────────────────────────────────────────────────

@Composable
private fun LgMorningDivider() {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Box(modifier = GlanceModifier.width(46.dp).height(2.dp)) {}
        Box(modifier = GlanceModifier.defaultWeight().height(2.dp).background(LgMorningSep)) {}
    }
}

@Composable
private fun LgEveningDivider() {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Box(modifier = GlanceModifier.width(46.dp).height(2.dp)) {}
        Box(modifier = GlanceModifier.defaultWeight().height(2.dp).background(LgEveningSep)) {}
    }
}

// Linea orizzontale sottile tra righe — mirror di FaintRowDivider in AgendaWidget.kt
@Composable
private fun LgHorizontalDivider() {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Box(modifier = GlanceModifier.width(46.dp).height(1.dp)) {}
        Box(modifier = GlanceModifier.defaultWeight().height(1.dp).background(LgFaintLine)) {}
    }
}
