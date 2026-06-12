package com.agenda.data.recurrence

import com.agenda.data.model.EventEntity
import com.agenda.data.model.TaskEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeParseException
import java.time.temporal.TemporalAdjusters

object RecurrenceEngine {

    /**
     * Proietta le occorrenze di un template ricorrente nella finestra [windowStart, windowEnd].
     * Eseguire su Dispatchers.Default: nessuna I/O, deterministico.
     *
     * Il contatore `count` viene incrementato per OGNI occorrenza a partire dall'anchor
     * (indipendentemente dalla finestra), così AFTER_COUNT è rispettato anche quando la finestra
     * non inizia dall'anchor.
     */
    fun expand(
        template: TaskEntity,
        windowStart: LocalDate,
        windowEnd: LocalDate
    ): List<LocalDate> {
        val recType = template.recurrenceType ?: return emptyList()
        val anchor = try {
            LocalDate.parse(template.dayDate)
        } catch (_: DateTimeParseException) {
            return emptyList()
        }
        val exceptions = parseExceptions(template.recurrenceExceptions)
        val endDate = template.recurrenceEndDate?.let {
            try { LocalDate.parse(it) } catch (_: DateTimeParseException) { null }
        }
        val countCap = template.recurrenceEndCount ?: Int.MAX_VALUE
        val effectiveEnd = if (endDate != null) minOf(windowEnd, endDate) else windowEnd
        if (anchor > effectiveEnd) return emptyList()

        return when (recType) {
            "DAILY" -> expandDaily(anchor, template.recurrenceInterval, countCap, windowStart, effectiveEnd, exceptions)
            "WEEKLY" -> expandWeekly(anchor, template.recurrenceInterval, parseWeekdays(template.recurrenceWeekdays), countCap, windowStart, effectiveEnd, exceptions)
            "MONTHLY_BY_DAY" -> expandMonthlyByDay(anchor, template.recurrenceInterval, countCap, windowStart, effectiveEnd, exceptions)
            "MONTHLY_BY_WEEKDAY" -> {
                val weekOfMonth = template.recurrenceWeekOfMonth ?: return emptyList()
                val weekdayVal = parseWeekdays(template.recurrenceWeekdays).firstOrNull() ?: return emptyList()
                expandMonthlyByWeekday(anchor, template.recurrenceInterval, weekOfMonth, weekdayVal, countCap, windowStart, effectiveEnd, exceptions)
            }
            "YEARLY" -> expandYearly(anchor, template.recurrenceInterval, countCap, windowStart, effectiveEnd, exceptions)
            else -> emptyList()
        }
    }

    fun expand(
        event: EventEntity,
        windowStart: LocalDate,
        windowEnd: LocalDate
    ): List<LocalDate> {
        val recType = event.recurrenceType ?: return emptyList()
        val anchor = try {
            LocalDate.parse(event.dayDate)
        } catch (_: DateTimeParseException) {
            return emptyList()
        }
        val exceptions = parseExceptions(event.recurrenceExceptions)
        val endDate = event.recurrenceEndDate?.let {
            try { LocalDate.parse(it) } catch (_: DateTimeParseException) { null }
        }
        val countCap = event.recurrenceEndCount ?: Int.MAX_VALUE
        val effectiveEnd = if (endDate != null) minOf(windowEnd, endDate) else windowEnd
        if (anchor > effectiveEnd) return emptyList()

        return when (recType) {
            "DAILY" -> expandDaily(anchor, event.recurrenceInterval, countCap, windowStart, effectiveEnd, exceptions)
            "WEEKLY" -> expandWeekly(anchor, event.recurrenceInterval, parseWeekdays(event.recurrenceWeekdays), countCap, windowStart, effectiveEnd, exceptions)
            "MONTHLY_BY_DAY" -> expandMonthlyByDay(anchor, event.recurrenceInterval, countCap, windowStart, effectiveEnd, exceptions)
            "MONTHLY_BY_WEEKDAY" -> {
                val weekOfMonth = event.recurrenceWeekOfMonth ?: return emptyList()
                val weekdayVal = parseWeekdays(event.recurrenceWeekdays).firstOrNull() ?: return emptyList()
                expandMonthlyByWeekday(anchor, event.recurrenceInterval, weekOfMonth, weekdayVal, countCap, windowStart, effectiveEnd, exceptions)
            }
            "YEARLY" -> expandYearly(anchor, event.recurrenceInterval, countCap, windowStart, effectiveEnd, exceptions)
            else -> emptyList()
        }
    }

    private fun expandDaily(
        anchor: LocalDate,
        interval: Int,
        countCap: Int,
        windowStart: LocalDate,
        effectiveEnd: LocalDate,
        exceptions: Set<LocalDate>
    ): List<LocalDate> {
        val result = mutableListOf<LocalDate>()
        var d = anchor
        var count = 0
        val safeInterval = maxOf(1, interval)
        while (d <= effectiveEnd && count < countCap) {
            if (d >= windowStart && d !in exceptions) result += d
            count++
            d = d.plusDays(safeInterval.toLong())
        }
        return result
    }

    private fun expandWeekly(
        anchor: LocalDate,
        interval: Int,
        weekdays: Set<DayOfWeek>,
        countCap: Int,
        windowStart: LocalDate,
        effectiveEnd: LocalDate,
        exceptions: Set<LocalDate>
    ): List<LocalDate> {
        if (weekdays.isEmpty()) return emptyList()
        val result = mutableListOf<LocalDate>()
        val safeInterval = maxOf(1, interval)
        // Allinea all'inizio ISO della settimana che contiene l'anchor
        var weekStart = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        var count = 0
        while (true) {
            for (wd in weekdays.sortedBy { it.value }) {
                val d = weekStart.plusDays((wd.value - 1).toLong())
                if (d < anchor) continue
                if (d > effectiveEnd || count >= countCap) return result
                if (d >= windowStart && d !in exceptions) result += d
                count++
            }
            weekStart = weekStart.plusWeeks(safeInterval.toLong())
        }
    }

    private fun expandMonthlyByDay(
        anchor: LocalDate,
        interval: Int,
        countCap: Int,
        windowStart: LocalDate,
        effectiveEnd: LocalDate,
        exceptions: Set<LocalDate>
    ): List<LocalDate> {
        val result = mutableListOf<LocalDate>()
        val targetDay = anchor.dayOfMonth
        val safeInterval = maxOf(1, interval)
        var ym = YearMonth.from(anchor)
        var count = 0
        while (true) {
            // CLAMP: 31 gen -> 28/29 feb, non skip
            val d = ym.atDay(minOf(targetDay, ym.lengthOfMonth()))
            if (d < anchor) {
                ym = ym.plusMonths(safeInterval.toLong())
                continue
            }
            if (d > effectiveEnd || count >= countCap) return result
            if (d >= windowStart && d !in exceptions) result += d
            count++
            ym = ym.plusMonths(safeInterval.toLong())
        }
    }

    private fun expandMonthlyByWeekday(
        anchor: LocalDate,
        interval: Int,
        weekOfMonth: Int,
        weekday: DayOfWeek,
        countCap: Int,
        windowStart: LocalDate,
        effectiveEnd: LocalDate,
        exceptions: Set<LocalDate>
    ): List<LocalDate> {
        val result = mutableListOf<LocalDate>()
        val safeInterval = maxOf(1, interval)
        var ym = YearMonth.from(anchor)
        var count = 0
        while (true) {
            if (ym.atDay(1) > effectiveEnd) return result
            val d = nthWeekdayOfMonth(ym, weekday, weekOfMonth)
            if (d != null && d >= anchor) {
                if (d > effectiveEnd || count >= countCap) return result
                if (d >= windowStart && d !in exceptions) result += d
                count++
            }
            ym = ym.plusMonths(safeInterval.toLong())
        }
    }

    private fun expandYearly(
        anchor: LocalDate,
        interval: Int,
        countCap: Int,
        windowStart: LocalDate,
        effectiveEnd: LocalDate,
        exceptions: Set<LocalDate>
    ): List<LocalDate> {
        val result = mutableListOf<LocalDate>()
        val safeInterval = maxOf(1, interval)
        var year = anchor.year
        var count = 0
        while (true) {
            if (year > effectiveEnd.year) return result
            val d = try {
                LocalDate.of(year, anchor.month, anchor.dayOfMonth)
            } catch (_: Exception) {
                // Feb 29 in anno non bisestile → skip
                null
            }
            if (d != null && d >= anchor) {
                if (d > effectiveEnd || count >= countCap) return result
                if (d >= windowStart && d !in exceptions) result += d
                count++
            }
            year += safeInterval
        }
    }

    private fun nthWeekdayOfMonth(ym: YearMonth, weekday: DayOfWeek, week: Int): LocalDate? {
        return try {
            val first = ym.atDay(1)
            if (week == -1) {
                // Ultimo weekday del mese
                ym.atEndOfMonth().with(TemporalAdjusters.previousOrSame(weekday))
            } else {
                // N-esimo weekday (1-based)
                val firstMatch = first.with(TemporalAdjusters.nextOrSame(weekday))
                val candidate = firstMatch.plusWeeks((week - 1).toLong())
                if (YearMonth.from(candidate) == ym) candidate else null
            }
        } catch (_: Exception) { null }
    }

    private fun parseExceptions(raw: String?): Set<LocalDate> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { it.trim().let { s -> try { LocalDate.parse(s) } catch (_: Exception) { null } } }
            .toSet()
    }

    private fun parseWeekdays(raw: String?): Set<DayOfWeek> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { it.trim().toIntOrNull()?.let { n -> if (n in 1..7) DayOfWeek.of(n) else null } }
            .toSet()
    }
}
