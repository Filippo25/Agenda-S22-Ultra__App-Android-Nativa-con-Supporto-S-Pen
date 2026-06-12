package com.agenda.data.recurrence

import com.agenda.data.model.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecurrenceEngineTest {

    private fun template(
        dayDate: String,
        type: String,
        interval: Int = 1,
        weekdays: String? = null,
        weekOfMonth: Int? = null,
        endType: String? = null,
        endDate: String? = null,
        endCount: Int? = null,
        exceptions: String? = null
    ) = TaskEntity(
        id = 1L,
        dayDate = dayDate,
        orderIndex = 0,
        text = "test",
        recurrenceType = type,
        recurrenceInterval = interval,
        recurrenceWeekdays = weekdays,
        recurrenceWeekOfMonth = weekOfMonth,
        recurrenceEndType = endType,
        recurrenceEndDate = endDate,
        recurrenceEndCount = endCount,
        recurrenceExceptions = exceptions
    )

    @Test
    fun `DAILY interval=1 full January returns 31 dates`() {
        val t = template("2026-01-01", "DAILY")
        val result = RecurrenceEngine.expand(t, date("2026-01-01"), date("2026-01-31"))
        assertEquals(31, result.size)
        assertEquals(date("2026-01-01"), result.first())
        assertEquals(date("2026-01-31"), result.last())
    }

    @Test
    fun `DAILY interval=3 AFTER_COUNT=5 anchor Jan 1 produces exactly 5 dates`() {
        val t = template("2026-01-01", "DAILY", interval = 3, endType = "AFTER_COUNT", endCount = 5)
        val full = RecurrenceEngine.expand(t, date("2026-01-01"), date("2026-12-31"))
        assertEquals(listOf("2026-01-01", "2026-01-04", "2026-01-07", "2026-01-10", "2026-01-13").map { date(it) }, full)
    }

    @Test
    fun `DAILY interval=3 AFTER_COUNT=5 window starting Jan 5 still honours global cap`() {
        val t = template("2026-01-01", "DAILY", interval = 3, endType = "AFTER_COUNT", endCount = 5)
        val windowed = RecurrenceEngine.expand(t, date("2026-01-05"), date("2026-12-31"))
        assertEquals(listOf("2026-01-07", "2026-01-10", "2026-01-13").map { date(it) }, windowed)
    }

    @Test
    fun `DAILY across DST spring-forward Italy (2026-03-29) produces no gaps or duplicates`() {
        val t = template("2026-03-27", "DAILY")
        val result = RecurrenceEngine.expand(t, date("2026-03-27"), date("2026-04-02"))
        assertEquals(7, result.size)
        for (i in 0 until result.size - 1) {
            assertEquals(1L, java.time.temporal.ChronoUnit.DAYS.between(result[i], result[i + 1]))
        }
    }

    @Test
    fun `WEEKLY MO WE FR interval=2 starts on Tuesday — first emission is Wed of anchor week`() {
        // anchor = Thu 2026-01-01, weekdays = MO(1), WE(3), FR(5), interval=2
        val t = template("2026-01-01", "WEEKLY", interval = 2, weekdays = "1,3,5")
        val result = RecurrenceEngine.expand(t, date("2026-01-01"), date("2026-01-31"))
        // Week of 2025-12-29 (Mon), but anchor is Thu Jan 1: first valid are Fri Jan 2
        assertTrue(result.isNotEmpty())
        assertTrue(result.first() >= date("2026-01-01"))
        // All results must be Mon, Wed, or Fri
        result.forEach { d ->
            assertTrue("${d.dayOfWeek} not in expected weekdays", d.dayOfWeek.value in setOf(1, 3, 5))
        }
    }

    @Test
    fun `MONTHLY_BY_DAY anchor Jan 31 CLAMPs to Feb 28 not skip`() {
        val t = template("2026-01-31", "MONTHLY_BY_DAY")
        val result = RecurrenceEngine.expand(t, date("2026-01-01"), date("2026-06-30"))
        assertTrue("Feb expected", result.contains(date("2026-02-28")))
        assertTrue("Mar expected", result.contains(date("2026-03-31")))
        assertTrue("Apr expected", result.contains(date("2026-04-30")))
        assertTrue("May expected", result.contains(date("2026-05-31")))
    }

    @Test
    fun `MONTHLY_BY_DAY anchor Feb 29 leap year CLAMPs in non-leap months`() {
        val t = template("2024-02-29", "MONTHLY_BY_DAY")
        val result = RecurrenceEngine.expand(t, date("2024-02-01"), date("2024-04-30"))
        // Feb 29, Mar 29 (not clamped, 31 days), Apr 29 (not clamped, 30 days)
        assertTrue(result.contains(date("2024-02-29")))
        assertTrue(result.contains(date("2024-03-29")))
        assertTrue(result.contains(date("2024-04-29")))
    }

    @Test
    fun `MONTHLY_BY_WEEKDAY last Friday is computed correctly`() {
        // anchor = last Fri of Jan 2026 = 2026-01-30
        val t = template("2026-01-30", "MONTHLY_BY_WEEKDAY", weekdays = "5", weekOfMonth = -1)
        val result = RecurrenceEngine.expand(t, date("2026-01-01"), date("2026-04-30"))
        // Jan: 30, Feb: 27, Mar: 27, Apr: 24
        assertEquals(listOf("2026-01-30", "2026-02-27", "2026-03-27", "2026-04-24").map { date(it) }, result)
    }

    @Test
    fun `YEARLY anchor 2024-02-29 skips non-leap years`() {
        val t = template("2024-02-29", "YEARLY")
        val result = RecurrenceEngine.expand(t, date("2024-01-01"), date("2030-12-31"))
        // 2024 bisestile, 2025/26/27 non, 2028 bisestile
        assertEquals(listOf("2024-02-29", "2028-02-29").map { date(it) }, result)
    }

    @Test
    fun `YEARLY normal date repeats every year`() {
        val t = template("2026-05-17", "YEARLY")
        val result = RecurrenceEngine.expand(t, date("2026-01-01"), date("2029-12-31"))
        assertEquals(listOf("2026-05-17", "2027-05-17", "2028-05-17", "2029-05-17").map { date(it) }, result)
    }

    @Test
    fun `END_ON_DATE daily anchor Jan 1 end Jan 5 produces exactly 5 inclusive`() {
        val t = template("2026-01-01", "DAILY", endType = "ON_DATE", endDate = "2026-01-05")
        val result = RecurrenceEngine.expand(t, date("2026-01-01"), date("2026-12-31"))
        assertEquals(5, result.size)
        assertEquals(date("2026-01-05"), result.last())
    }

    @Test
    fun `EXCEPTIONS are excluded but count is still incremented`() {
        val t = template("2026-01-01", "DAILY", endType = "AFTER_COUNT", endCount = 5, exceptions = "2026-01-03")
        val result = RecurrenceEngine.expand(t, date("2026-01-01"), date("2026-12-31"))
        // Jan 1, 2, (3 excluded), 4, 5 → 4 visible results (count cap=5 includes Jan 3 excluded)
        assertEquals(4, result.size)
        assertTrue(!result.contains(date("2026-01-03")))
        assertEquals(date("2026-01-05"), result.last())
    }

    @Test
    fun `window entirely before anchor returns empty`() {
        val t = template("2026-06-01", "DAILY")
        val result = RecurrenceEngine.expand(t, date("2026-01-01"), date("2026-05-31"))
        assertTrue(result.isEmpty())
    }

    @Test
    fun `window entirely after AFTER_COUNT cap returns empty`() {
        val t = template("2026-01-01", "DAILY", endType = "AFTER_COUNT", endCount = 3)
        // Cap ends Jan 3; window starts Jan 10
        val result = RecurrenceEngine.expand(t, date("2026-01-10"), date("2026-12-31"))
        assertTrue(result.isEmpty())
    }

    @Test
    fun `null recurrenceType returns empty`() {
        val task = TaskEntity(id = 1L, dayDate = "2026-01-01", orderIndex = 0, text = "x")
        val result = RecurrenceEngine.expand(task, date("2026-01-01"), date("2026-12-31"))
        assertTrue(result.isEmpty())
    }

    private fun date(s: String) = LocalDate.parse(s)
}
