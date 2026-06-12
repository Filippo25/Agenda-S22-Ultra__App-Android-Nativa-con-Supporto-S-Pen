package com.agenda.data.repository

import com.agenda.data.model.TaskEntity
import com.agenda.data.recurrence.DayEvent
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

interface TaskRepository {
    fun getTasksForDay(date: String): Flow<List<TaskEntity>>
    suspend fun getTasksForDaySync(date: String): List<TaskEntity>
    suspend fun upsertTask(task: TaskEntity): Long
    suspend fun updateTask(task: TaskEntity)
    suspend fun deleteTask(task: TaskEntity)
    suspend fun completeTask(taskId: Long)
    suspend fun uncompleteTask(taskId: Long)
    suspend fun getNextOrderIndex(date: String): Int
    suspend fun getTasksWithReminders(fromDate: String): List<TaskEntity>
    suspend fun getTaskByDateAndRow(date: String, rowIndex: Int): TaskEntity?
    suspend fun updateOrderIndex(taskId: Long, newIndex: Int)
    fun observeEarliestOverdueDate(today: String): Flow<String?>

    // ── Ricorrenza ────────────────────────────────────────────────────────────
    fun observeDayEvents(date: LocalDate): Flow<List<DayEvent>>
    fun observeMonthEvents(yearMonth: YearMonth): Flow<Map<LocalDate, List<DayEvent>>>
    suspend fun getDayEventsSync(date: LocalDate): List<DayEvent>
    suspend fun setOccurrenceCompleted(templateId: Long, date: LocalDate, completed: Boolean)
    suspend fun skipOccurrence(templateId: Long, date: LocalDate)
}
