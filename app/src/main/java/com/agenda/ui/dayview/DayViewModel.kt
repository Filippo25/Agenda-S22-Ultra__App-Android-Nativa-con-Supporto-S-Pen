package com.agenda.ui.dayview

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenda.data.model.EventEntity
import com.agenda.data.model.TaskEntity
import com.agenda.data.preferences.SettingsDataStore
import com.agenda.data.recurrence.DayEvent
import com.agenda.data.recurrence.EventOccurrence
import com.agenda.data.repository.EventRepository
import com.agenda.data.repository.TaskRepository
import com.agenda.data.repository.UpsertResult
import com.agenda.notification.ReminderScheduler
import com.agenda.widget.AgendaWidget
import com.agenda.widget.AgendaWidgetLarge
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.agenda.AgendaApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private const val TAG = "DayViewModel"

// Mappa emoji → parole chiave per auto-tagging (case-insensitive, primo match vince)
private val EMOJI_KEYWORDS: Map<String, List<String>> = mapOf(
    "💼" to listOf("lavoro", "ufficio", "colloquio", "riunione", "meeting", "cliente", "presentazione", "progetto"),
    "💻" to listOf("computer", "coding", "programmare", "sviluppare", "deploy", "commit", "debug"),
    "📞" to listOf("chiamata", "telefonare", "chiamare", "telefonata", "chiamo"),
    "💬" to listOf("messaggio", "rispondere", "risposta", "whatsapp", "sms", "email", "mail"),
    "📅" to listOf("appuntamento", "prenotazione", "visita", "scadenza", "promemoria", "agenda"),
    "🏠" to listOf("casa", "pulizie", "pulire", "spazzare", "aspirare"),
    "🛒" to listOf("spesa", "supermercato", "negozio", "acquisti", "shopping", "comprare"),
    "🏋️" to listOf("palestra", "gym", "allenamento", "fitness", "pesi", "workout", "allenarmi"),
    "🏃" to listOf("corsa", "correre", "jogging", "camminata", "camminare", "passeggiata"),
    "☕" to listOf("caffè", "caffe", "pausa", "bar", "colazione"),
    "🍽️" to listOf("pranzo", "cena", "mangiare", "ristorante", "pranzare", "cenare", "pasto"),
    "📚" to listOf("studio", "studiare", "lezione", "compiti", "ripetizioni"),
    "🎓" to listOf("esame", "laurea", "corso", "scuola", "università"),
    "💰" to listOf("pagare", "pagamento", "banca", "bolletta", "fattura", "rata", "mutuo", "bonifico", "soldi"),
    "🔧" to listOf("riparazione", "riparare", "aggiustare", "manutenzione", "tecnico", "idraulico", "elettricista"),
    "🚗" to listOf("macchina", "guidare", "benzina", "parcheggio", "tagliando", "revisione", "automobile"),
    "✈️" to listOf("volo", "aereo", "viaggio", "vacanza", "partire", "aeroporto"),
    "🎉" to listOf("festa", "compleanno", "festeggiare", "party", "evento", "anniversario", "celebrare"),
    "💊" to listOf("pillola", "pillole", "medicina", "farmacia", "farmaco", "antibiotico", "medico", "dottore"),
    "📝" to listOf("appunto", "nota", "annotare", "scrivere"),
    "💡" to listOf("idea", "brainstorming", "piano", "strategia"),
    "⭐" to listOf("importante", "priorità", "critico", "fondamentale"),
    "⚠️" to listOf("attenzione", "pericolo", "avviso", "problema", "urgente"),
    "🎯" to listOf("obiettivo", "goal", "scopo", "traguardo", "risultato", "target")
)

private fun suggestEmoji(text: String): String? {
    val lower = text.lowercase()
    return EMOJI_KEYWORDS.entries.firstOrNull { (_, keywords) ->
        keywords.any { keyword -> lower.contains(keyword) }
    }?.key
}

// Stato semaforo: arretrati sui giorni precedenti a oggi
enum class OverdueCategory { NONE, YESTERDAY_ONLY, OLDER }

data class OverdueState(
    val category: OverdueCategory,
    val earliestOverdueDate: LocalDate?   // null quando category == NONE
)

// Stato di editing centralizzato — sopravvive a recomposition e focus loss
data class EditingState(
    val rowIndex: Int = -1,
    val text: String = "",
    val task: TaskEntity? = null,    // null = nuova task, non-null = task esistente
    val textSize: Int = 2,
    val textColor: Int = 0,
    val emoji: String? = null,
    val isActive: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DayViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val eventRepository: EventRepository,
    private val settingsDataStore: SettingsDataStore,
    @param:ApplicationContext private val context: Context
) : ViewModel() {

    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate

    val tasksForDay: StateFlow<List<TaskEntity>> = _selectedDate
        .flatMapLatest { date ->
            taskRepository.getTasksForDay(date.format(formatter))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Flow di task per una data specifica — usato da ogni pagina del pager
    fun tasksForDateFlow(date: LocalDate): Flow<List<TaskEntity>> =
        taskRepository.getTasksForDay(date.format(formatter))

    // Solo occorrenze virtuali (da template ricorrenti) per una data — sezione read-only in DayContent
    fun virtualEventsForDateFlow(date: LocalDate): Flow<List<DayEvent>> =
        taskRepository.observeDayEvents(date).map { events -> events.filter { it.isVirtual } }

    // Tutti gli EventOccurrence (festività + eventi utente) per una data
    fun eventsForDateFlow(date: LocalDate): Flow<List<EventOccurrence>> =
        eventRepository.observeEventsForDay(date)

    fun upsertEvent(event: EventEntity, onConflict: (String) -> Unit = {}) = viewModelScope.launch {
        when (val r = eventRepository.upsert(event)) {
            is UpsertResult.Success -> { /* notifiche: TODO Fase 10 */ }
            is UpsertResult.HolidayConflict -> onConflict("Esiste già la festività '${r.holidayName}'")
        }
    }

    fun deleteEvent(event: EventEntity) = viewModelScope.launch {
        eventRepository.delete(event)
    }

    fun skipEventOccurrence(occ: EventOccurrence) = viewModelScope.launch {
        if (occ.event != null && occ.isVirtual)
            eventRepository.skipOccurrence(occ.event.id, occ.date)
    }

    val separatorInterval: StateFlow<Int> = settingsDataStore.separatorInterval
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 7)

    val extraRows: StateFlow<Int> = settingsDataStore.extraRows
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Ticker al minuto — copre il passaggio di mezzanotte senza riavviare l'app
    private val todayTicker: Flow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(60_000L)
        }
    }.distinctUntilChanged()

    val overdueState: StateFlow<OverdueState> = todayTicker
        .flatMapLatest { today ->
            taskRepository.observeEarliestOverdueDate(today.format(formatter))
                .map { earliestStr -> computeOverdueState(earliestStr, today) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            OverdueState(OverdueCategory.NONE, null)
        )

    private fun computeOverdueState(earliestStr: String?, today: LocalDate): OverdueState {
        if (earliestStr == null) return OverdueState(OverdueCategory.NONE, null)
        val earliest  = LocalDate.parse(earliestStr)
        val yesterday = today.minusDays(1)
        val category  = if (earliest.isBefore(yesterday))
            OverdueCategory.OLDER
        else
            OverdueCategory.YESTERDAY_ONLY
        return OverdueState(category, earliest)
    }

    // Stato di editing centralizzato
    private val _editingState = MutableStateFlow(EditingState())
    val editingState: StateFlow<EditingState> = _editingState

    // Mutex che serializza i salvataggi: impedisce double-INSERT e race condition
    private val saveMutex = Mutex()

    // Stack undo/redo per modifiche di formattazione durante l'editing
    private val editingHistory = ArrayDeque<EditingState>(50)
    private val editingFuture = ArrayDeque<EditingState>(50)
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo

    private fun recordHistory() {
        val current = _editingState.value
        if (!current.isActive) return
        if (editingHistory.isNotEmpty() && editingHistory.last() == current) return
        editingHistory.addLast(current)
        editingFuture.clear()
        if (editingHistory.size > 50) editingHistory.removeFirst()
        _canUndo.value = editingHistory.size > 1
        _canRedo.value = false
    }

    fun undo() {
        if (editingHistory.size <= 1) return
        val current = editingHistory.removeLast()
        editingFuture.addFirst(current)
        _editingState.value = editingHistory.last()
        _canUndo.value = editingHistory.size > 1
        _canRedo.value = true
    }

    fun redo() {
        if (editingFuture.isEmpty()) return
        val next = editingFuture.removeFirst()
        editingHistory.addLast(next)
        _editingState.value = next
        _canUndo.value = true
        _canRedo.value = editingFuture.isNotEmpty()
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    // Inizia editing di una riga — salva automaticamente la riga precedente se attiva
    fun startEdit(rowIndex: Int) {
        val current = _editingState.value
        if (current.isActive && current.rowIndex != rowIndex && current.text.isNotBlank()) {
            saveCurrentTask()
        }
        val existingTask = tasksForDay.value.find { it.orderIndex == rowIndex }
        val initialState = EditingState(
            rowIndex = rowIndex,
            text = existingTask?.text ?: "",
            task = existingTask,
            textSize = existingTask?.textSize ?: 2,
            textColor = existingTask?.textColor ?: 0,
            emoji = existingTask?.emoji,
            isActive = true
        )
        _editingState.value = initialState
        editingHistory.clear()
        editingFuture.clear()
        editingHistory.addLast(initialState)
        _canUndo.value = false
        _canRedo.value = false
    }

    fun updateEditText(newText: String) {
        _editingState.update { current ->
            val autoEmoji = if (current.emoji == null) suggestEmoji(newText) else null
            current.copy(text = newText, emoji = autoEmoji ?: current.emoji)
        }
    }

    fun updateEditTextSize(size: Int) {
        _editingState.update { it.copy(textSize = size) }
        recordHistory()
    }

    fun updateEditTextColor(color: Int) {
        _editingState.update { it.copy(textColor = color) }
        recordHistory()
    }

    fun updateEditEmoji(emoji: String?) {
        _editingState.update { it.copy(emoji = emoji) }
        recordHistory()
    }

    /**
     * Salva la task corrente in modo thread-safe.
     *
     * Protezioni implementate:
     * 1. Mutex: serializza i salvataggi — il secondo chiama "UPDATE" invece di "INSERT"
     *    se il primo ha già inserito la riga nel frattempo.
     * 2. savedRowIndex guard: aggiorna _editingState.task SOLO se siamo ancora
     *    sulla stessa riga, evitando che l'id della riga 3 finisca nello stato della riga 5.
     * 3. DB check anti-duplicate: dentro il Mutex verifica se la posizione è già occupata
     *    prima di fare un INSERT, così due coroutine concorrenti non creano duplicati.
     * 4. try/catch: qualsiasi SQLiteException viene loggata senza crashare la coroutine.
     */
    fun saveCurrentTask() {
        val state = _editingState.value
        if (!state.isActive || state.rowIndex < 0 || state.text.isBlank()) return
        launchSave(state)
    }

    private fun launchSave(snapshot: EditingState) {
        // dateStr viene catturato qui (fuori dalla coroutine) per puntare al giorno
        // in editing al momento della chiamata, non al giorno eventualmente cambiato dopo
        val dateStr = _selectedDate.value.format(formatter)
        val savedRowIndex = snapshot.rowIndex

        viewModelScope.launch {
            saveMutex.withLock {
                // Dentro il Mutex: usa lo stato più fresco se siamo ancora sulla stessa riga
                // (l'utente ha continuato a scrivere mentre aspettavamo il lock)
                val fresh = _editingState.value
                val stateToSave = when {
                    fresh.isActive && fresh.rowIndex == savedRowIndex && fresh.text.isNotBlank() -> fresh
                    snapshot.text.isNotBlank() -> snapshot
                    else -> return@withLock
                }

                val entityText = stateToSave.text.trim()
                if (entityText.isBlank()) return@withLock

                // Per task nuove usa dateStr catturato al momento della chiamata;
                // per task esistenti usa il dayDate già salvato nell'entity
                val dayDate = stateToSave.task?.dayDate ?: dateStr

                try {
                    if (stateToSave.task != null && stateToSave.task.id > 0L) {
                        // Task esistente con ID valido → UPDATE
                        taskRepository.updateTask(
                            stateToSave.task.copy(
                                text = entityText,
                                textSize = stateToSave.textSize,
                                textColor = stateToSave.textColor,
                                emoji = stateToSave.emoji
                            )
                        )
                    } else {
                        // Task potenzialmente nuova — verifica prima se la posizione è già occupata
                        // (anti-duplicato: due coroutine concorrenti non devono fare due INSERT)
                        val existing = taskRepository.getTaskByDateAndRow(dayDate, savedRowIndex)
                        if (existing != null) {
                            // Qualcuno ha già inserito questa riga → UPDATE
                            taskRepository.updateTask(
                                existing.copy(
                                    text = entityText,
                                    textSize = stateToSave.textSize,
                                    textColor = stateToSave.textColor,
                                    emoji = stateToSave.emoji
                                )
                            )
                            // Aggiorna il task reference nello stato solo se la riga è ancora attiva
                            _editingState.update { current ->
                                if (current.isActive && current.rowIndex == savedRowIndex) {
                                    current.copy(task = existing)
                                } else current
                            }
                        } else {
                            // INSERT: nessun duplicato, la posizione è libera
                            val newEntity = TaskEntity(
                                dayDate = dayDate,
                                orderIndex = savedRowIndex,
                                text = entityText,
                                textSize = stateToSave.textSize,
                                textColor = stateToSave.textColor,
                                emoji = stateToSave.emoji
                            )
                            val newId = taskRepository.upsertTask(newEntity)
                            // Aggiorna l'id nello stato SOLO se la riga è ancora quella corrente
                            // (guard contro BUG: startEdit cambia riga prima che questa coroutine finisca)
                            _editingState.update { current ->
                                if (current.isActive && current.rowIndex == savedRowIndex) {
                                    current.copy(task = newEntity.copy(id = newId))
                                } else current
                            }
                        }
                    }
                    triggerWidgetUpdate()
                } catch (e: Exception) {
                    Log.e(TAG, "Errore salvataggio task riga $savedRowIndex: ${e.message}")
                }
            }
        }
    }

    // Termina editing: salva se c'è testo, cancella dal DB se svuotata, poi resetta
    fun finishEdit() {
        val state = _editingState.value
        if (!state.isActive) {
            _editingState.value = EditingState()
            return
        }
        if (state.text.isBlank()) {
            // Auto-delete: solo se la task era già persistita (task != null).
            // Una nuova task mai salvata (task == null) viene semplicemente scartata.
            state.task?.let { deleteTask(it) }
        } else {
            saveCurrentTask()
        }
        _editingState.value = EditingState()
    }

    // Salva editing corrente e resetta — usato per cambio data/navigazione
    fun clearEditing() {
        val state = _editingState.value
        if (!state.isActive) return
        if (state.text.isBlank()) {
            state.task?.let { deleteTask(it) }
        } else {
            saveCurrentTask()
        }
        _editingState.value = EditingState()
    }

    // Gestisce perdita di focus con guard per evitare interferenze con startEdit
    fun handleFocusLost(rowIndex: Int) {
        val state = _editingState.value
        if (!state.isActive || state.rowIndex != rowIndex) return
        if (state.text.isBlank()) {
            state.task?.let { deleteTask(it) }
            _editingState.value = EditingState()
        } else {
            saveCurrentTask()
        }
    }

    // Converte la task corrente in sotto-impegno della task precedente
    fun makeSubTask() {
        val state = _editingState.value
        if (state.rowIndex <= 0 || state.task == null) return
        val parentTask = tasksForDay.value.find { it.orderIndex == state.rowIndex - 1 } ?: return
        val updated = state.task.copy(parentTaskId = parentTask.id)
        _editingState.update { it.copy(task = updated) }
        viewModelScope.launch {
            try {
                taskRepository.updateTask(updated)
            } catch (e: Exception) {
                Log.e(TAG, "Errore make subtask: ${e.message}")
            }
        }
    }

    fun clearReminder(task: TaskEntity) {
        viewModelScope.launch {
            try {
                // Cancella gli alarm PRIMA dell'aggiornamento: dopo il copy i campi sono null
                // e effectiveOffsets() restituisce lista vuota, causando leak degli alarm originali.
                try {
                    ReminderScheduler.cancelReminder(context, task)
                } catch (_: SecurityException) { /* no-op */ }
                taskRepository.updateTask(
                    task.copy(
                        reminderTime = null,
                        reminderOffset = null,
                        reminderOffsets = null
                    )
                )
                triggerWidgetUpdate()
            } catch (e: Exception) {
                Log.e(TAG, "Errore clearReminder: ${e.message}")
            }
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            try {
                taskRepository.updateTask(task)
                try {
                    ReminderScheduler.scheduleReminder(context, task)
                } catch (_: SecurityException) { /* no-op: notifica non programmata */ }
                triggerWidgetUpdate()
            } catch (e: Exception) {
                Log.e(TAG, "Errore updateTask: ${e.message}")
            }
        }
    }

    fun completeTask(taskId: Long) {
        viewModelScope.launch {
            try {
                taskRepository.completeTask(taskId)
                triggerWidgetUpdate()
            } catch (e: Exception) {
                Log.e(TAG, "Errore completeTask: ${e.message}")
            }
        }
    }

    fun uncompleteTask(taskId: Long) {
        viewModelScope.launch {
            try {
                taskRepository.uncompleteTask(taskId)
                triggerWidgetUpdate()
            } catch (e: Exception) {
                Log.e(TAG, "Errore uncompleteTask: ${e.message}")
            }
        }
    }

    // Sposta una task a una nuova riga (drag&drop): se la riga target è libera fa
    // un semplice update; se è occupata fa uno swap usando un indice temporaneo (-1)
    // per evitare violazioni transitorie di unicità per (dayDate, orderIndex).
    fun moveTaskToRow(task: TaskEntity, newRowIndex: Int) {
        val maxRow = separatorInterval.value * 3 + extraRows.value
        if (newRowIndex < 0 || newRowIndex >= maxRow || newRowIndex == task.orderIndex) return
        viewModelScope.launch {
            saveMutex.withLock {
                try {
                    val target = taskRepository.getTaskByDateAndRow(task.dayDate, newRowIndex)
                    if (target == null) {
                        taskRepository.updateOrderIndex(task.id, newRowIndex)
                    } else if (target.id != task.id) {
                        // Swap: parcheggia la task corrente su -1, sposta la target,
                        // poi posiziona la task corrente nella nuova riga.
                        taskRepository.updateOrderIndex(task.id, -1)
                        taskRepository.updateOrderIndex(target.id, task.orderIndex)
                        taskRepository.updateOrderIndex(task.id, newRowIndex)
                    }
                    triggerWidgetUpdate()
                } catch (e: Exception) {
                    Log.e(TAG, "Errore moveTaskToRow: ${e.message}")
                }
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            try {
                taskRepository.deleteTask(task)
                if (task.reminderTime != null) {
                    try {
                        ReminderScheduler.cancelReminder(context, task)
                    } catch (_: SecurityException) { /* no-op */ }
                }
                triggerWidgetUpdate()
            } catch (e: Exception) {
                Log.e(TAG, "Errore deleteTask: ${e.message}")
            }
        }
    }

    fun toggleVirtualCompletion(event: DayEvent) {
        viewModelScope.launch {
            try {
                taskRepository.setOccurrenceCompleted(
                    event.task.id,
                    event.occurrenceDate,
                    !event.effectiveIsCompleted
                )
            } catch (e: Exception) {
                Log.e(TAG, "Errore toggleVirtualCompletion: ${e.message}")
            }
        }
    }

    fun skipOccurrence(event: DayEvent) {
        viewModelScope.launch {
            try {
                taskRepository.skipOccurrence(event.task.id, event.occurrenceDate)
            } catch (e: Exception) {
                Log.e(TAG, "Errore skipOccurrence: ${e.message}")
            }
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            try {
                if (task.isCompleted) {
                    taskRepository.uncompleteTask(task.id)
                } else {
                    taskRepository.completeTask(task.id)
                }
                triggerWidgetUpdate()
            } catch (e: Exception) {
                Log.e(TAG, "Errore toggleCompletion: ${e.message}")
            }
        }
    }

    fun restoreTask(task: TaskEntity) {
        viewModelScope.launch {
            try {
                taskRepository.upsertTask(task)
                try {
                    ReminderScheduler.scheduleReminder(context, task)
                } catch (_: SecurityException) { /* no-op */ }
                triggerWidgetUpdate()
            } catch (e: Exception) {
                Log.e(TAG, "Errore restoreTask: ${e.message}")
            }
        }
    }

    // Aggiorna il widget home screen dopo ogni operazione di write.
    // Usa appScope (legato all'Application) invece di viewModelScope per evitare
    // che la coroutine venga cancellata prima che updateAll completi.
    private fun triggerWidgetUpdate() {
        val appScope = (context.applicationContext as AgendaApp).appScope
        appScope.launch {
            try {
                AgendaWidget().updateAll(context)
                AgendaWidgetLarge().updateAll(context)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Widget update failed", e)
            }
        }
    }
}
