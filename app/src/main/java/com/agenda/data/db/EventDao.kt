package com.agenda.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.agenda.data.model.EventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("""
        SELECT * FROM events
        WHERE recurrenceType IS NULL AND dayDate BETWEEN :start AND :end
        ORDER BY time IS NULL, time ASC, createdAt ASC
    """)
    fun observeSinglesInRange(start: String, end: String): Flow<List<EventEntity>>

    @Query("""
        SELECT * FROM events
        WHERE recurrenceType IS NOT NULL AND dayDate <= :end
        ORDER BY createdAt ASC
    """)
    fun observeTemplates(end: String): Flow<List<EventEntity>>

    @Query("""
        SELECT * FROM events
        WHERE dayDate = :date AND recurrenceType IS NULL
        ORDER BY time IS NULL, time ASC, createdAt ASC
    """)
    fun observeSinglesForDay(date: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY createdAt ASC")
    suspend fun getAllOnce(): List<EventEntity>

    @Query("SELECT * FROM events WHERE recurrenceType IS NOT NULL ORDER BY createdAt ASC")
    suspend fun getAllTemplatesSync(): List<EventEntity>

    @Query("SELECT * FROM events WHERE dayDate = :date AND recurrenceType IS NULL ORDER BY time IS NULL, time ASC, createdAt ASC")
    suspend fun getSinglesForDaySync(date: String): List<EventEntity>

    // Variante suspend della range query — usata dal widget calendario per
    // caricare tutti i 42 giorni della griglia con una sola query.
    @Query("""
        SELECT * FROM events
        WHERE recurrenceType IS NULL AND dayDate BETWEEN :start AND :end
        ORDER BY time IS NULL, time ASC, createdAt ASC
    """)
    suspend fun getSinglesInRangeSync(start: String, end: String): List<EventEntity>

    @Upsert
    suspend fun upsert(event: EventEntity): Long

    @Delete
    suspend fun delete(event: EventEntity)

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: Long): EventEntity?

    @Query("""
        SELECT COUNT(*) FROM events
        WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))
        AND dayDate = :date
        AND id != :excludingId
    """)
    suspend fun countByNameAndDate(name: String, date: String, excludingId: Long = -1): Int

    // Svuota la tabella — usato dall'import backup dentro la transazione
    @Query("DELETE FROM events")
    suspend fun deleteAll()
}
