package com.agenda.widget

import androidx.glance.appwidget.GlanceAppWidgetReceiver

class AgendaWidgetCalendarReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = AgendaWidgetCalendar()
}
