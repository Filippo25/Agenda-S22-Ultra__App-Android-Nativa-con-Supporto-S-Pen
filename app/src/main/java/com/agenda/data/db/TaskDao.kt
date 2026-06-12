package com.agenda.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.agenda.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks WHERE dayDate = :date ORDER BY orderIndex ASC")
    fun getTasksForDay(date: String): Flow<List<TaskEntity>>

    // Versione sincrona per widget Glance
    @Query("SELECT * FROM tasks WHERE dayDate = :date ORDER BY orderIndex ASC")
    suspend fun getTasksForDaySync(date: String): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("UPDATE tasks SET isCompleted = 1 WHERE id = :taskId")
    suspend fun completeTask(taskId: Long)

    @Query("UPDATE tasks SET isCompleted = 0 WHERE id = :taskId")
    suspend fun uncompleteTask(taskId: Long)

    @Query("SELECT MAX(orderIndex) FROM tasks WHERE dayDate = :date")
    suspend fun getMaxOrderIndex(date: String): Int?

    // Cerca una task per posizione esatta — usato per prevenire INSERT duplicati
    @Query("SELECT * FROM tasks WHERE dayDate = :date AND orderIndex = :rowIndex LIMIT 1")
    suspend fun getTaskByDateAndRow(date: String, rowIndex: Int): TaskEntity?

    @Query("UPDATE tasks SET orderIndex = :newIndex WHERE id = :taskId")
    suspend fun updateOrderIndex(taskId: Long, newIndex: Int)

    // Per riprogrammare notifiche dopo boot
    @Query("SELECT * FROM tasks WHERE reminderTime IS NOT NULL AND dayDate >= :fromDate")
    suspend fun getTasksWithReminders(fromDate: String): List<TaskEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAllOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    // Data più antica con almeno una task incompleta e non-vuota, strettamente
    // precedente a :today. NULL se non esistono arretrati. Usato dal pallino-salute.
    @Query("""
        SELECT MIN(dayDate) FROM tasks
        WHERE dayDate < :today
          AND isCompleted = 0
          AND LENGTH(TRIM(text)) > 0
    """)
    fun observeEarliestOverdueDate(today: String): Flow<String?>

    // ── Ricorrenza ────────────────────────────────────────────────────────────

    // Task singole (non ricorrenti) in un intervallo di date — per la vista mensile
    @Query("SELECT * FROM tasks WHERE recurrenceType IS NULL AND dayDate BETWEEN :start AND :end ORDER BY orderIndex ASC")
    fun observeSinglesInRange(start: String, end: String): Flow<List<TaskEntity>>

    // Template ricorrenti il cui anchor è ≤ end della finestra — da espandere in-memory
    @Query("SELECT * FROM tasks WHERE recurrenceType IS NOT NULL AND dayDate <= :end ORDER BY orderIndex ASC")
    fun observeRecurringTemplates(end: String): Flow<List<TaskEntity>>

    // Versione sincrona dei template ricorrenti (usata da widget e getDayEventsSync)
    @Query("SELECT * FROM tasks WHERE recurrenceType IS NOT NULL")
    suspend fun getAllRecurringTemplatesSync(): List<TaskEntity>

    // Svuota la tabella — usato dall'import backup dentro la transazione
    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}
