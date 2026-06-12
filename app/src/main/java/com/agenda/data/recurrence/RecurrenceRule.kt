package com.agenda.data.recurrence

import java.time.DayOfWeek
import java.time.LocalDate

sealed class RecurrenceEnd {
    object Never : RecurrenceEnd()
    data class OnDate(val date: LocalDate) : RecurrenceEnd()
    data class AfterCount(val count: Int) : RecurrenceEnd()
}

sealed class RecurrenceRule {
    object None : RecurrenceRule()

    data class Daily(
        val interval: Int = 1,
        val end: RecurrenceEnd = RecurrenceEnd.Never
    ) : RecurrenceRule()

    data class Weekly(
        val interval: Int = 1,
        val weekdays: Set<DayOfWeek>,
        val end: RecurrenceEnd = RecurrenceEnd.Never
    ) : RecurrenceRule()

    data class MonthlyByDay(
        val interval: Int = 1,
        val end: RecurrenceEnd = RecurrenceEnd.Never
    ) : RecurrenceRule()

    data class MonthlyByWeekday(
        val interval: Int = 1,
        val weekOfMonth: Int,        // 1..4 o -1 per "ultimo"
        val weekday: DayOfWeek,
        val end: RecurrenceEnd = RecurrenceEnd.Never
    ) : RecurrenceRule()

    data class Yearly(
        val interval: Int = 1,
        val end: RecurrenceEnd = RecurrenceEnd.Never
    ) : RecurrenceRule()
}
