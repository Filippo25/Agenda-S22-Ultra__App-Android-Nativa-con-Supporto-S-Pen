package com.agenda.data.repository

import android.util.Log
import com.agenda.data.db.RecurrenceOverrideDao
import com.agenda.data.db.TaskDao
import com.agenda.data.model.RecurrenceOverrideEntity
import com.agenda.data.model.TaskEntity
import com.agenda.data.recurrence.DayEvent
import com.agenda.data.recurrence.RecurrenceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao,
    private val overrideDao: RecurrenceOverrideDao
) : TaskRepository {

    private val fmt = DateTimeFormatter.ISO_LOCAL_DATE

    override fun getTasksForDay(date: String): Flow<List<TaskEntity>> =
        taskDao.getTasksForDay(date)

    override suspend fun getTasksForDaySync(date: String): List<TaskEntity> =
        taskDao.getTasksForDaySync(date)

    override suspend fun upsertTask(task: TaskEntity): Long =
        taskDao.upsertTask(task)

    override suspend fun updateTask(task: TaskEntity) =
        taskDao.updateTask(task)

    override suspend fun deleteTask(task: TaskEntity) =
        taskDao.deleteTask(task)

    override suspend fun completeTask(taskId: Long) =
        taskDao.completeTask(taskId)

    override suspend fun uncompleteTask(taskId: Long) =
        taskDao.uncompleteTask(taskId)

    override suspend fun getNextOrderIndex(date: String): Int =
        (taskDao.getMaxOrderIndex(date) ?: -1) + 1

    override suspend fun getTasksWithReminders(fromDate: String): List<TaskEntity> =
        taskDao.getTasksWithReminders(fromDate)

    override suspend fun getTaskByDateAndRow(date: String, rowIndex: Int): TaskEntity? =
        taskDao.getTaskByDateAndRow(date, rowIndex)

    override suspend fun updateOrderIndex(taskId: Long, newIndex: Int) =
        taskDao.updateOrderIndex(taskId, newIndex)

    override fun observeEarliestOverdueDate(today: String): Flow<String?> =
        taskDao.observeEarliestOverdueDate(today)

    // ── Ricorrenza ────────────────────────────────────────────────────────────

    override fun observeDayEvents(date: LocalDate): Flow<List<DayEvent>> {
        val dateStr = date.format(fmt)
        val singlesFlow = taskDao.getTasksForDay(dateStr)
        val templatesFlow = taskDao.observeRecurringTemplates(dateStr)
        return combine(singlesFlow, templatesFlow) { singles, templates ->
            val overrides = if (templates.isNotEmpty())
                overrideDao.getForDay(templates.map { it.id }, dateStr)
            else emptyList()
            val overrideMap = overrides.associateBy { it.templateId }
            val realEvents = singles.map { DayEvent(it, isVirtual = false, occurrenceDate = date) }
            val virtualEvents = templates.flatMap { template ->
                val occurrences = try {
                    RecurrenceEngine.expand(template, date, date)
                } catch (e: Exception) {
                    Log.w("RecurrenceEngine", "Skip malformed template id=${template.id}", e)
                    emptyList()
                }
                occurrences.map { _ ->
                    DayEvent(
                        task = template,
                        isVirtual = true,
                        occurrenceDate = date,
                        isCompletedOverride = overrideMap[template.id]?.isCompleted
                    )
                }
            }
            realEvents + virtualEvents.sortedBy { it.task.createdAt }
        }.flowOn(Dispatchers.Default)
    }

    override fun observeMonthEvents(yearMonth: YearMonth): Flow<Map<LocalDate, List<DayEvent>>> {
        val first = yearMonth.atDay(1)
        val last = yearMonth.atEndOfMonth()
        val firstStr = first.format(fmt)
        val lastStr = last.format(fmt)
        val singlesFlow = taskDao.observeSinglesInRange(firstStr, lastStr)
        val templatesFlow = taskDao.observeRecurringTemplates(lastStr)
        // combine è una suspend transform → possiamo chiamare suspend fun dentro
        return combine(singlesFlow, templatesFlow) { singles, templates ->
            val overrides = if (templates.isNotEmpty())
                overrideDao.getAllForTemplates(templates.map { it.id }, firstStr, lastStr)
            else emptyList()
            buildMonthMap(singles, templates, overrides, first, last, yearMonth)
        }.flowOn(Dispatchers.Default)
    }

    private fun buildMonthMap(
        singles: List<TaskEntity>,
        templates: List<TaskEntity>,
        overrides: List<RecurrenceOverrideEntity>,
        first: LocalDate,
        last: LocalDate,
        yearMonth: YearMonth
    ): Map<LocalDate, List<DayEvent>> {
        val map = LinkedHashMap<LocalDate, MutableList<DayEvent>>()
        for (task in singles) {
            val d = LocalDate.parse(task.dayDate, fmt)
            map.getOrPut(d) { mutableListOf() }
                .add(DayEvent(task, isVirtual = false, occurrenceDate = d))
        }
        val overrideMap = overrides.associateBy { it.templateId to it.occurrenceDate }
        for (template in templates) {
            val occurrences = try {
                RecurrenceEngine.expand(template, first, last)
            } catch (e: Exception) {
                Log.w("RecurrenceEngine", "Skip malformed template id=${template.id}", e)
                emptyList()
            }
            for (d in occurrences) {
                val key = template.id to d.format(fmt)
                val ov = overrideMap[key]
                map.getOrPut(d) { mutableListOf() }
                    .add(DayEvent(
                        task = template,
                        isVirtual = true,
                        occurrenceDate = d,
                        isCompletedOverride = ov?.isCompleted
                    ))
            }
        }
        return map.mapValues { (_, list) ->
            val real = list.filter { !it.isVirtual }.sortedBy { it.task.orderIndex }
            val virtual = list.filter { it.isVirtual }.sortedBy { it.task.createdAt }
            real + virtual
        }
    }

    override suspend fun getDayEventsSync(date: LocalDate): List<DayEvent> {
        val dateStr = date.format(fmt)
        val singles = taskDao.getTasksForDaySync(dateStr)
        val templates = taskDao.getAllRecurringTemplatesSync()
        val overrideIds = templates.map { it.id }
        val overrides = if (overrideIds.isNotEmpty()) overrideDao.getForDay(overrideIds, dateStr) else emptyList()
        val overrideMap = overrides.associateBy { it.templateId }
        val realEvents = singles.map { DayEvent(it, isVirtual = false, occurrenceDate = date) }
        val virtualEvents = templates.flatMap { template ->
            val occurrences = try {
                RecurrenceEngine.expand(template, date, date)
            } catch (e: Exception) {
                Log.w("RecurrenceEngine", "Skip malformed template id=${template.id}", e)
                emptyList()
            }
            occurrences.map { _ ->
                DayEvent(
                    task = template,
                    isVirtual = true,
                    occurrenceDate = date,
                    isCompletedOverride = overrideMap[template.id]?.isCompleted
                )
            }
        }
        return realEvents + virtualEvents.sortedBy { it.task.createdAt }
    }

    override suspend fun setOccurrenceCompleted(templateId: Long, date: LocalDate, completed: Boolean) {
        overrideDao.upsert(RecurrenceOverrideEntity(templateId, date.format(fmt), completed))
    }

    override suspend fun skipOccurrence(templateId: Long, date: LocalDate) {
        // Lookup diretto su chiave primaria invece di scansionare le task del giorno
        val template = taskDao.getTaskById(templateId) ?: return
        val dateStr = date.format(fmt)
        val existing = template.recurrenceExceptions
        val updated = if (existing.isNullOrBlank()) dateStr
                      else "$existing,$dateStr"
        taskDao.updateTask(template.copy(recurrenceExceptions = updated))
    }
}
