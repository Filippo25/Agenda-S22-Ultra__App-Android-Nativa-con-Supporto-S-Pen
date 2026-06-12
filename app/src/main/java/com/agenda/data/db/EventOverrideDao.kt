package com.agenda.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.agenda.data.model.EventOverrideEntity

@Dao
interface EventOverrideDao {

    @Query("""
        SELECT * FROM event_overrides
        WHERE eventId IN (:ids) AND occurrenceDate BETWEEN :start AND :end
    """)
    suspend fun getAllInRange(ids: List<Long>, start: String, end: String): List<EventOverrideEntity>

    @Query("""
        SELECT * FROM event_overrides
        WHERE eventId IN (:ids) AND occurrenceDate = :date
    """)
    suspend fun getForDay(ids: List<Long>, date: String): List<EventOverrideEntity>

    @Query("SELECT * FROM event_overrides WHERE eventId = :eventId")
    suspend fun getAllForEvent(eventId: Long): List<EventOverrideEntity>

    @Upsert
    suspend fun upsert(override: EventOverrideEntity)

    @Query("DELETE FROM event_overrides WHERE eventId = :eventId AND occurrenceDate = :date")
    suspend fun delete(eventId: Long, date: String)

    // Svuota la tabella — usato dall'import backup dentro la transazione
    @Query("DELETE FROM event_overrides")
    suspend fun deleteAll()
}
