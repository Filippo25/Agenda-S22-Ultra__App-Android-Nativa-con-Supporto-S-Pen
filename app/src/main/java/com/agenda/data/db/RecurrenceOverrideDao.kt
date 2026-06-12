package com.agenda.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.agenda.data.model.RecurrenceOverrideEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurrenceOverrideDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: RecurrenceOverrideEntity)

    @Query("DELETE FROM recurrence_overrides WHERE templateId = :templateId AND occurrenceDate = :date")
    suspend fun delete(templateId: Long, date: String)

    @Query("SELECT * FROM recurrence_overrides WHERE templateId IN (:ids) AND occurrenceDate BETWEEN :start AND :end")
    fun observeInRange(ids: List<Long>, start: String, end: String): Flow<List<RecurrenceOverrideEntity>>

    @Query("SELECT * FROM recurrence_overrides WHERE templateId IN (:ids) AND occurrenceDate = :date")
    suspend fun getForDay(ids: List<Long>, date: String): List<RecurrenceOverrideEntity>

    @Query("SELECT * FROM recurrence_overrides WHERE templateId = :templateId")
    suspend fun getAllForTemplate(templateId: Long): List<RecurrenceOverrideEntity>

    @Query("SELECT * FROM recurrence_overrides WHERE templateId IN (:ids) AND occurrenceDate BETWEEN :start AND :end")
    suspend fun getAllForTemplates(ids: List<Long>, start: String, end: String): List<RecurrenceOverrideEntity>

    // Svuota la tabella — usato dall'import backup dentro la transazione
    @Query("DELETE FROM recurrence_overrides")
    suspend fun deleteAll()
}
