package com.agenda.data.recurrence

import com.agenda.data.model.TaskEntity
import java.time.DayOfWeek
import java.time.LocalDate

object RecurrenceMapper {

    fun fromEntity(task: TaskEntity): RecurrenceRule {
        val type = task.recurrenceType ?: return RecurrenceRule.None
        val end = parseEnd(task)
        return when (type) {
            "DAILY" -> RecurrenceRule.Daily(task.recurrenceInterval, end)
            "WEEKLY" -> RecurrenceRule.Weekly(
                interval = task.recurrenceInterval,
                weekdays = parseWeekdays(task.recurrenceWeekdays),
                end = end
            )
            "MONTHLY_BY_DAY" -> RecurrenceRule.MonthlyByDay(task.recurrenceInterval, end)
            "MONTHLY_BY_WEEKDAY" -> RecurrenceRule.MonthlyByWeekday(
                interval = task.recurrenceInterval,
                weekOfMonth = task.recurrenceWeekOfMonth ?: 1,
                weekday = parseWeekdays(task.recurrenceWeekdays).firstOrNull() ?: DayOfWeek.MONDAY,
                end = end
            )
            "YEARLY" -> RecurrenceRule.Yearly(task.recurrenceInterval, end)
            else -> RecurrenceRule.None
        }
    }

    fun applyToEntity(task: TaskEntity, rule: RecurrenceRule): TaskEntity = when (rule) {
        RecurrenceRule.None -> task.copy(
            recurrenceType = null,
            recurrenceInterval = 1,
            recurrenceWeekdays = null,
            recurrenceWeekOfMonth = null,
            recurrenceEndType = null,
            recurrenceEndDate = null,
            recurrenceEndCount = null
        )
        is RecurrenceRule.Daily -> task.copy(
            recurrenceType = "DAILY",
            recurrenceInterval = rule.interval,
            recurrenceWeekdays = null,
            recurrenceWeekOfMonth = null
        ).applyEnd(rule.end)
        is RecurrenceRule.Weekly -> task.copy(
            recurrenceType = "WEEKLY",
            recurrenceInterval = rule.interval,
            recurrenceWeekdays = rule.weekdays.sortedBy { it.value }.joinToString(",") { it.value.toString() },
            recurrenceWeekOfMonth = null
        ).applyEnd(rule.end)
        is RecurrenceRule.MonthlyByDay -> task.copy(
            recurrenceType = "MONTHLY_BY_DAY",
            recurrenceInterval = rule.interval,
            recurrenceWeekdays = null,
            recurrenceWeekOfMonth = null
        ).applyEnd(rule.end)
        is RecurrenceRule.MonthlyByWeekday -> task.copy(
            recurrenceType = "MONTHLY_BY_WEEKDAY",
            recurrenceInterval = rule.interval,
            recurrenceWeekdays = rule.weekday.value.toString(),
            recurrenceWeekOfMonth = rule.weekOfMonth
        ).applyEnd(rule.end)
        is RecurrenceRule.Yearly -> task.copy(
            recurrenceType = "YEARLY",
            recurrenceInterval = rule.interval,
            recurrenceWeekdays = null,
            recurrenceWeekOfMonth = null
        ).applyEnd(rule.end)
    }

    private fun TaskEntity.applyEnd(end: RecurrenceEnd): TaskEntity = when (end) {
        RecurrenceEnd.Never -> copy(recurrenceEndType = "NEVER", recurrenceEndDate = null, recurrenceEndCount = null)
        is RecurrenceEnd.OnDate -> copy(recurrenceEndType = "ON_DATE", recurrenceEndDate = end.date.toString(), recurrenceEndCount = null)
        is RecurrenceEnd.AfterCount -> copy(recurrenceEndType = "AFTER_COUNT", recurrenceEndDate = null, recurrenceEndCount = end.count)
    }

    private fun parseEnd(task: TaskEntity): RecurrenceEnd = when (task.recurrenceEndType) {
        "ON_DATE" -> task.recurrenceEndDate?.let {
            try { RecurrenceEnd.OnDate(LocalDate.parse(it)) } catch (_: Exception) { RecurrenceEnd.Never }
        } ?: RecurrenceEnd.Never
        "AFTER_COUNT" -> task.recurrenceEndCount?.let { RecurrenceEnd.AfterCount(it) } ?: RecurrenceEnd.Never
        else -> RecurrenceEnd.Never
    }

    private fun parseWeekdays(raw: String?): Set<DayOfWeek> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { it.trim().toIntOrNull()?.let { n -> if (n in 1..7) DayOfWeek.of(n) else null } }
            .toSet()
    }
}
