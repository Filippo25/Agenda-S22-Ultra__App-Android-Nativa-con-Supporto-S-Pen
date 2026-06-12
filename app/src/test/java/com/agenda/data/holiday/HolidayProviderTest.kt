package com.agenda.data.holiday

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HolidayProviderTest {

    @Test
    fun `Easter 2024 is March 31`() {
        assertEquals(LocalDate.of(2024, 3, 31), HolidayProvider.easterSunday(2024))
    }

    @Test
    fun `Easter 2025 is April 20`() {
        assertEquals(LocalDate.of(2025, 4, 20), HolidayProvider.easterSunday(2025))
    }

    @Test
    fun `Easter 2026 is April 5`() {
        assertEquals(LocalDate.of(2026, 4, 5), HolidayProvider.easterSunday(2026))
    }

    @Test
    fun `December 25 is Natale`() {
        assertEquals("Natale", HolidayProvider.nameFor(LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun `forRange returns holidays in range`() {
        val range = HolidayProvider.forRange(
            LocalDate.of(2026, 12, 24),
            LocalDate.of(2026, 12, 26)
        )
        assertEquals(setOf("Natale", "Santo Stefano"), range.values.toSet())
    }

    @Test
    fun `isHoliday true for Ferragosto`() {
        assert(HolidayProvider.isHoliday(LocalDate.of(2026, 8, 15)))
    }

    @Test
    fun `isHoliday false for random day`() {
        assert(!HolidayProvider.isHoliday(LocalDate.of(2026, 7, 1)))
    }
}
