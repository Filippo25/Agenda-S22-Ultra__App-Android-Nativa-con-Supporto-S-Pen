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
import androidx.glance.LocalContext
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

// ─────────────────────────────────────────────────────────────────────
// Provider di colore — usano le risorse values/colors_widget.xml con
// override in values-night/colors_widget.xml per il tema scuro.
// ─────────────────────────────────────────────────────────────────────

// Sfondo: LightBackground/DarkBackground con alpha 75% (fil wallpaper)
private val WidgetBackground = ColorProvider(R.color.widget_background)

// Linea rossa verticale (mirror di TaskRow.kt: RedLine / RedLineDark)
private val RowRedLine = ColorProvider(R.color.widget_row_red_line)

// Separatori fasce orarie (mirror di DayContent.kt: morningColor / eveningColor)
private val MorningColor = ColorProvider(R.color.widget_separator_morning)
private val EveningColor = ColorProvider(R.color.widget_separator_evening)

// Linea orizzontale sottile tra task (mirror di DayContent.kt: rowSeparatorColor)
private val FaintLine = ColorProvider(R.color.widget_row_separator)

// ─────────────────────────────────────────────────────────────────────
// Tipi eterogenei per la LazyColumn
// ─────────────────────────────────────────────────────────────────────

private sealed interface WidgetItem {
    data class TaskRow(val task: TaskEntity) : WidgetItem
    data object MorningSeparator : WidgetItem  // fascia mattina — blu
    data object EveningSeparator : WidgetItem  // fascia sera — ambra
}

// ─────────────────────────────────────────────────────────────────────
// Costruzione lista: inietta separatori alle stesse soglie di DayContent
// Logica: separator1 = separatorInterval, separator2 = separatorInterval * 2
// ─────────────────────────────────────────────────────────────────────

private fun buildWidgetItems(
    tasks: List<TaskEntity>,
    separatorInterval: Int
): List<WidgetItem> {
    val sep1 = separatorInterval
    val sep2 = separatorInterval * 2
    val out = mutableListOf<WidgetItem>()
    var prev = -1              // sentinel: garantisce emissione prima della prima task
    var morningEmitted = false
    var eveningEmitted = false
    for (task in tasks) {
        val curr = task.orderIndex
        if (!morningEmitted && prev < sep1 && curr >= sep1) {
            out += WidgetItem.MorningSeparator
            morningEmitted = true
        }
        if (!eveningEmitted && prev < sep2 && curr >= sep2) {
            out += WidgetItem.EveningSeparator
            eveningEmitted = true
        }
        out += WidgetItem.TaskRow(task)
        prev = curr
    }
    return out
}

// ─────────────────────────────────────────────────────────────────────
// Widget principale
// ─────────────────────────────────────────────────────────────────────

class AgendaWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val db = AppDatabase.getInstance(context)
        val tasks = db.taskDao().getTasksForDaySync(today)
            .filter { it.text.isNotBlank() }
            .sortedBy { it.orderIndex }
        val separatorInterval = context.widgetEntryPoint()
            .settingsDataStore()
            .separatorInterval
            .first()
        val widgetItems = buildWidgetItems(tasks, separatorInterval)
        val dateHeader = widgetDateHeader(LocalDate.now())
        val isDark = (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        provideContent {
            GlanceTheme {
                WidgetContent(widgetItems = widgetItems, dateHeader = dateHeader, isDark = isDark)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────
// Composable radice
// ─────────────────────────────────────────────────────────────────────

@Composable
private fun WidgetContent(widgetItems: List<WidgetItem>, dateHeader: String, isDark: Boolean) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBackground)
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Text(
            text = dateHeader,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = GlanceTheme.colors.onSurfaceVariant
            )
        )

        if (widgetItems.isEmpty()) {
            Text(
                text = LocalContext.current.getString(R.string.widget_empty_today),
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = GlanceTheme.colors.onSurfaceVariant
                ),
                modifier = GlanceModifier.padding(top = 12.dp)
            )
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize().padding(top = 8.dp)) {
                items(widgetItems) { widgetItem ->
                    when (widgetItem) {
                        is WidgetItem.MorningSeparator -> MorningDivider()
                        is WidgetItem.EveningSeparator -> EveningDivider()
                        is WidgetItem.TaskRow -> Column {
                            WidgetTaskRow(widgetItem.task, isDark)
                            FaintRowDivider()
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────
// Riga task — mirror di TaskRow.kt
// Layout: [orario 44dp] [linea rossa 2dp] [spazio 8dp] [emoji?] [testo]
// ─────────────────────────────────────────────────────────────────────

@Composable
private fun WidgetTaskRow(task: TaskEntity, isDark: Boolean) {
    val completed = task.isCompleted
    val textHue: Color? = taskTextHue(task.textColor, isDark)
    val baseColor: ColorProvider = when {
        textHue == null && completed -> ColorProvider(
            (if (isDark) Color.White else Color.Black).copy(alpha = 0.5f)
        )
        textHue != null && completed -> ColorProvider(textHue.copy(alpha = 0.5f))
        textHue != null              -> ColorProvider(textHue)
        else                         -> GlanceTheme.colors.onSurface
    }
    val style = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = baseColor,
        textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
    )
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(36.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1) Cella orario — 44dp (zona sinistra del Timeline)
        Text(
            text = task.reminderTime?.takeIf { it.isNotBlank() } ?: "",
            style = style.copy(fontSize = 13.sp),
            maxLines = 1,
            modifier = GlanceModifier.width(44.dp)
        )
        // 2) Linea rossa verticale — 2dp x altezza intera riga
        Box(modifier = GlanceModifier.width(2.dp).fillMaxHeight().background(RowRedLine)) {}
        // 3) Spazio fisso dopo la linea (mirror home: Spacer 8dp)
        Box(modifier = GlanceModifier.width(8.dp).fillMaxHeight()) {}
        // 4) Emoji opzionale — visibile solo se presente
        if (!task.emoji.isNullOrBlank()) {
            Text(
                text = task.emoji,
                style = style,
                maxLines = 1,
                modifier = GlanceModifier.padding(end = 4.dp)
            )
        }
        // 5) Testo task — occupa lo spazio rimanente grazie a RowScope.defaultWeight()
        Text(
            text = task.text.trim(),
            style = style,
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
    }
}

// ─────────────────────────────────────────────────────────────────────
// Divisori cromatici — mirror di DayContent.kt
// Struttura Row: [spazio 46dp trasparente] [linea colorata a larghezza piena]
// 46dp = 44dp (orario) + 2dp (linea rossa) — allineato con il bordo del testo
// ─────────────────────────────────────────────────────────────────────

@Composable
private fun MorningDivider() {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Box(modifier = GlanceModifier.width(46.dp).height(2.dp)) {}
        Box(modifier = GlanceModifier.defaultWeight().height(2.dp).background(MorningColor)) {}
    }
}

@Composable
private fun EveningDivider() {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Box(modifier = GlanceModifier.width(46.dp).height(2.dp)) {}
        Box(modifier = GlanceModifier.defaultWeight().height(2.dp).background(EveningColor)) {}
    }
}

// Linea sottile tra task (mirror di DayContent.kt rowSeparatorColor, start=46dp)
@Composable
private fun FaintRowDivider() {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Box(modifier = GlanceModifier.width(46.dp).height(1.dp)) {}
        Box(modifier = GlanceModifier.defaultWeight().height(1.dp).background(FaintLine)) {}
    }
}
