package com.agenda.data.recurrence

import com.agenda.data.model.EventEntity
import java.time.LocalDate

data class EventOccurrence(
    val event: EventEntity?,       // null solo per le festività nazionali
    val date: LocalDate,
    val isVirtual: Boolean,        // true = occorrenza proiettata da template ricorrente
    val isHoliday: Boolean,        // true = festività nazionale (event == null)
    val holidayName: String? = null
)
