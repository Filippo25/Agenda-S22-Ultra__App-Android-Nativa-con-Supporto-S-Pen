package com.agenda.ui.monthgrid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenda.data.recurrence.EventOccurrence
import com.agenda.data.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MonthCalendarViewModel @Inject constructor(
    private val eventRepository: EventRepository
) : ViewModel() {

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    val currentMonth: StateFlow<YearMonth> = _currentMonth

    /**
     * Bucket per giorno con gli eventi/festività/compleanni.
     * Copre i 3 mesi (precedente, corrente, successivo) per supportare
     * la visualizzazione dei giorni "fuori mese" nella griglia 6×7.
     */
    val buckets: StateFlow<Map<LocalDate, MonthDayBucket>> = _currentMonth
        .flatMapLatest { ym ->
            val months = listOf(ym.minusMonths(1), ym, ym.plusMonths(1))
            combine(months.map { eventRepository.observeEventsForMonth(it) }) { arr ->
                val eventsMap = arr.fold(emptyMap<LocalDate, List<EventOccurrence>>()) { acc, m -> acc + m }
                buildBuckets(eventsMap)
            }
        }
        .catch { e ->
            android.util.Log.e("MonthCalendar", "buckets flow failed", e)
            emit(emptyMap())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    fun navigateTo(yearMonth: YearMonth) {
        _currentMonth.value = yearMonth
    }

    fun navigateToYearMonth(yearMonth: YearMonth) {
        _currentMonth.value = yearMonth
    }

    fun jumpToToday() {
        _currentMonth.value = YearMonth.now()
    }

    private fun buildBuckets(
        eventsMap: Map<LocalDate, List<EventOccurrence>>
    ): Map<LocalDate, MonthDayBucket> =
        eventsMap.mapValues { (_, events) -> MonthDayBucket(events = events) }
}
