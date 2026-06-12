package com.agenda.data.holiday

import java.time.LocalDate

object HolidayProvider {

    private val cache = mutableMapOf<Int, Map<LocalDate, String>>()

    fun forYear(year: Int): Map<LocalDate, String> = cache.getOrPut(year) { compute(year) }

    fun forRange(start: LocalDate, end: LocalDate): Map<LocalDate, String> {
        val out = mutableMapOf<LocalDate, String>()
        for (y in start.year..end.year) {
            forYear(y).forEach { (d, name) -> if (d in start..end) out[d] = name }
        }
        return out
    }

    fun isHoliday(date: LocalDate): Boolean = forYear(date.year).containsKey(date)

    fun nameFor(date: LocalDate): String? = forYear(date.year)[date]

    private fun compute(year: Int): Map<LocalDate, String> {
        val easter = easterSunday(year)
        return mapOf(
            LocalDate.of(year, 1, 1)   to "Capodanno",
            LocalDate.of(year, 1, 6)   to "Epifania",
            easter                      to "Pasqua",
            easter.plusDays(1)          to "Pasquetta",
            LocalDate.of(year, 4, 25)  to "Festa della Liberazione",
            LocalDate.of(year, 5, 1)   to "Festa del Lavoro",
            LocalDate.of(year, 6, 2)   to "Festa della Repubblica",
            LocalDate.of(year, 8, 15)  to "Ferragosto",
            LocalDate.of(year, 11, 1)  to "Tutti i Santi",
            LocalDate.of(year, 12, 8)  to "Immacolata",
            LocalDate.of(year, 12, 25) to "Natale",
            LocalDate.of(year, 12, 26) to "Santo Stefano"
        )
    }

    // Algoritmo di Meeus/Jones/Butcher — Pasqua gregoriana
    internal fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100; val c = year % 100
        val d = b / 4; val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4; val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }
}
