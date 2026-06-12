package com.agenda.ui.monthgrid

import com.agenda.data.recurrence.EventOccurrence

/**
 * Dati aggregati per una singola cella del calendario mensile.
 * Contiene gli eventi/festività/compleanni del giorno, in ordine
 * di priorità visiva (festività → compleanno → eventi normali).
 */
data class MonthDayBucket(
    val events: List<EventOccurrence> = emptyList()
)
