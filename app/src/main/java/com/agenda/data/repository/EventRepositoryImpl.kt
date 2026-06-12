package com.agenda.data.repository

import android.util.Log
import com.agenda.data.db.EventDao
import com.agenda.data.db.EventOverrideDao
import com.agenda.data.holiday.HolidayProvider
import com.agenda.data.model.EventEntity
import com.agenda.data.model.EventOverrideEntity
import com.agenda.data.recurrence.EventOccurrence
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
class EventRepositoryImpl @Inject constructor(
    private val eventDao: EventDao,
    private val overrideDao: EventOverrideDao
) : EventRepository {

    private val fmt = DateTimeFormatter.ISO_LOCAL_DATE

    override fun observeEventsForDay(date: LocalDate): Flow<List<EventOccurrence>> {
        val dateStr = date.format(fmt)
        val singlesFlow = eventDao.observeSinglesForDay(dateStr)
        val templatesFlow = eventDao.observeTemplates(dateStr)
        return combine(singlesFlow, templatesFlow) { singles, templates ->
            val overrides = if (templates.isNotEmpty())
                overrideDao.getForDay(templates.map { it.id }, dateStr)
            else emptyList()
            val overrideMap = overrides.associateBy { it.eventId }

            val holidayOccurrences = HolidayProvider.forYear(date.year)
                .filter { (d, _) -> d == date }
                .map { (d, name) ->
                    EventOccurrence(event = null, date = d, isVirtual = false, isHoliday = true, holidayName = name)
                }
            val singleOccurrences = singles.map {
                EventOccurrence(it, date, isVirtual = false, isHoliday = false)
            }
            val virtualOccurrences = templates.flatMap { template ->
                val dates = try {
                    RecurrenceEngine.expand(template, date, date)
                } catch (e: Exception) {
                    Log.w("EventRepository", "Skip template id=${template.id}", e)
                    emptyList()
                }
                dates.mapNotNull { _ ->
                    val ov = overrideMap[template.id]
                    if (ov?.isSkipped == true) null
                    else EventOccurrence(template, date, isVirtual = true, isHoliday = false)
                }
            }
            holidayOccurrences + singleOccurrences + virtualOccurrences
        }.flowOn(Dispatchers.Default)
    }

    override fun observeEventsForMonth(yearMonth: YearMonth): Flow<Map<LocalDate, List<EventOccurrence>>> {
        val first = yearMonth.atDay(1)
        val last = yearMonth.atEndOfMonth()
        val firstStr = first.format(fmt)
        val lastStr = last.format(fmt)
        val singlesFlow = eventDao.observeSinglesInRange(firstStr, lastStr)
        val templatesFlow = eventDao.observeTemplates(lastStr)
        return combine(singlesFlow, templatesFlow) { singles, templates ->
            val overrides = if (templates.isNotEmpty())
                overrideDao.getAllInRange(templates.map { it.id }, firstStr, lastStr)
            else emptyList()
            buildMonthMap(singles, templates, overrides, first, last)
        }.flowOn(Dispatchers.Default)
    }

    private fun buildMonthMap(
        singles: List<EventEntity>,
        templates: List<EventEntity>,
        overrides: List<EventOverrideEntity>,
        first: LocalDate,
        last: LocalDate
    ): Map<LocalDate, List<EventOccurrence>> {
        val map = LinkedHashMap<LocalDate, MutableList<EventOccurrence>>()

        // Festività
        HolidayProvider.forRange(first, last).forEach { (d, name) ->
            map.getOrPut(d) { mutableListOf() }
                .add(EventOccurrence(event = null, date = d, isVirtual = false, isHoliday = true, holidayName = name))
        }

        // Single events
        for (ev in singles) {
            val d = LocalDate.parse(ev.dayDate, fmt)
            map.getOrPut(d) { mutableListOf() }
                .add(EventOccurrence(ev, d, isVirtual = false, isHoliday = false))
        }

        // Ricorrenze
        val overrideMap = overrides.associateBy { it.eventId to it.occurrenceDate }
        for (template in templates) {
            val dates = try {
                RecurrenceEngine.expand(template, first, last)
            } catch (e: Exception) {
                Log.w("EventRepository", "Skip template id=${template.id}", e)
                emptyList()
            }
            for (d in dates) {
                val key = template.id to d.format(fmt)
                val ov = overrideMap[key]
                if (ov?.isSkipped == true) continue
                map.getOrPut(d) { mutableListOf() }
                    .add(EventOccurrence(template, d, isVirtual = true, isHoliday = false))
            }
        }
        return map.mapValues { (_, list) ->
            val holidays = list.filter { it.isHoliday }
            val events = list.filter { !it.isHoliday }.sortedWith(
                Comparator { a, b ->
                    val ta = a.event?.time
                    val tb = b.event?.time
                    when {
                        ta == null && tb == null -> 0
                        ta == null -> 1
                        tb == null -> -1
                        else -> ta.compareTo(tb)
                    }
                }
            )
            holidays + events
        }
    }

    override suspend fun upsert(event: EventEntity): UpsertResult {
        if (event.category == "NORMAL") {
            val date = try { LocalDate.parse(event.dayDate) } catch (_: Exception) { null }
            if (date != null) {
                val holidayName = HolidayProvider.nameFor(date)
                if (holidayName != null && holidayName.trim().equals(event.name.trim(), ignoreCase = true)) {
                    return UpsertResult.HolidayConflict(holidayName)
                }
            }
        }
        val id = eventDao.upsert(event)
        return UpsertResult.Success(id)
    }

    override suspend fun delete(event: EventEntity) {
        eventDao.delete(event)
    }

    override suspend fun skipOccurrence(eventId: Long, date: LocalDate) {
        overrideDao.upsert(EventOverrideEntity(eventId, date.format(fmt), isSkipped = true))
    }

    override suspend fun getEventsForDaySync(date: LocalDate): List<EventOccurrence> {
        val dateStr = date.format(fmt)
        val singles = eventDao.getSinglesForDaySync(dateStr)
        val templates = eventDao.getAllTemplatesSync()
        val overrides = if (templates.isNotEmpty())
            overrideDao.getForDay(templates.map { it.id }, dateStr)
        else emptyList()
        val overrideMap = overrides.associateBy { it.eventId }

        val holidayOccurrences = HolidayProvider.forYear(date.year)
            .filter { (d, _) -> d == date }
            .map { (d, name) ->
                EventOccurrence(event = null, date = d, isVirtual = false, isHoliday = true, holidayName = name)
            }
        val singleOccurrences = singles.map {
            EventOccurrence(it, date, isVirtual = false, isHoliday = false)
        }
        val virtualOccurrences = templates.flatMap { template ->
            val dates = try {
                RecurrenceEngine.expand(template, date, date)
            } catch (e: Exception) {
                Log.w("EventRepository", "Skip template id=${template.id}", e)
                emptyList()
            }
            dates.mapNotNull { _ ->
                val ov = overrideMap[template.id]
                if (ov?.isSkipped == true) null
                else EventOccurrence(template, date, isVirtual = true, isHoliday = false)
            }
        }
        return holidayOccurrences + singleOccurrences + virtualOccurrences
    }
}
