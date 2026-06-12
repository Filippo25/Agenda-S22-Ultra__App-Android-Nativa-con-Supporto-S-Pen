package com.agenda.data.repository

import com.agenda.data.model.EventEntity
import com.agenda.data.recurrence.EventOccurrence
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

sealed class UpsertResult {
    data class Success(val id: Long) : UpsertResult()
    data class HolidayConflict(val holidayName: String) : UpsertResult()
}

interface EventRepository {
    fun observeEventsForDay(date: LocalDate): Flow<List<EventOccurrence>>
    fun observeEventsForMonth(yearMonth: YearMonth): Flow<Map<LocalDate, List<EventOccurrence>>>
    suspend fun upsert(event: EventEntity): UpsertResult
    suspend fun delete(event: EventEntity)
    suspend fun skipOccurrence(eventId: Long, date: LocalDate)
    suspend fun getEventsForDaySync(date: LocalDate): List<EventOccurrence>
}
