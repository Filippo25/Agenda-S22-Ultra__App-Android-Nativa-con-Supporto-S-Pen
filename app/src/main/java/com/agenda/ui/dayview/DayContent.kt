package com.agenda.ui.dayview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import com.agenda.ui.theme.isAppDark
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.agenda.data.recurrence.DayEvent
import com.agenda.data.recurrence.EventOccurrence
import com.agenda.ui.theme.TaskBlue
import com.agenda.ui.theme.TaskBlueDark
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import kotlin.math.max
import kotlin.math.roundToInt
import com.agenda.ui.drawing.DrawingCanvas
import com.agenda.ui.drawing.DrawingViewModel
import com.agenda.ui.theme.SeparatorDark
import com.agenda.ui.theme.SeparatorLight
import com.agenda.ui.theme.SeparatorMorningDark
import com.agenda.ui.theme.SeparatorMorningLight
import com.agenda.ui.theme.SeparatorEveningDark
import com.agenda.ui.theme.SeparatorEveningLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate


@Composable
fun DayContent(
    date: LocalDate,
    separatorInterval: Int,
    extraRows: Int,
    dayViewModel: DayViewModel,
    drawingViewModel: DrawingViewModel,
    snackbarHostState: SnackbarHostState,
    scrollState: ScrollState,
    editingRowIndex: Int,
    editText: String,
    currentTextSize: Int,
    currentTextColor: Int,
    currentEmoji: String?,
    onStartEdit: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onDoneEditing: () -> Unit,
    onFocusLost: (Int) -> Unit,
    onTimeZoneTap: (Int) -> Unit,
    onAddEvent: () -> Unit = {},
    onEditEvent: (EventOccurrence) -> Unit = {},
    onPullToOpenNotepad: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val isDark = isAppDark()
    val rowSeparatorColor = if (isDark) SeparatorDark else SeparatorLight
    val morningColor = if (isDark) SeparatorMorningDark else SeparatorMorningLight
    val eveningColor = if (isDark) SeparatorEveningDark else SeparatorEveningLight

    // ── Pull-to-reveal state ─────────────────────────────────────────────────
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { 88.dp.toPx() }
    val maxOverPullPx = with(density) { 140.dp.toPx() }
    val holdDurationMs = 600L

    val pullPx = remember { Animatable(0f) }
    var fingerDown by remember { mutableStateOf(false) }
    var isArmed by remember { mutableStateOf(false) }
    var indicatorVisible by remember { mutableStateOf(false) }
    val showDelayMs = 120L
    val triggerShowPx = with(density) { 16.dp.toPx() }

    // NestedScrollConnection: intercetta l'over-scroll verso il basso (lista al top)
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Up-drag mentre la reveal è espansa: ritrai la reveal prima di scrollare la lista
                if (source == NestedScrollSource.UserInput && available.y < 0f && pullPx.value > 0f) {
                    val retract = max(available.y, -pullPx.value)
                    scope.launch { pullPx.snapTo((pullPx.value + retract).coerceAtLeast(0f)) }
                    return Offset(0f, retract)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset, available: Offset, source: NestedScrollSource
            ): Offset {
                // Down-drag non consumato dalla lista (siamo al top): alimenta la reveal con damping elastico
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    // Damping rubber-band: cresce da 1.0x a 0.2x man mano che ci avviciniamo al cap
                    val damping = 1f - (pullPx.value / maxOverPullPx).coerceAtMost(0.8f)
                    val delta = available.y * damping
                    scope.launch { pullPx.snapTo((pullPx.value + delta).coerceAtMost(maxOverPullPx)) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
        }
    }

    // Observer tocco dito: Initial pass, non consumante → non interferisce con
    // lo stylus interceptor a monte (che filtra PointerType.Stylus) né con il pager
    val pressObserver = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                fingerDown = e.changes.any { it.pressed && it.type == PointerType.Touch }
            }
        }
    }

    // Pull-to-reveal: due LaunchedEffect con key disgiunte. LE1 gestisce l'arm sequence;
    // LE2 gestisce il rilascio. La separazione è necessaria perché durante animateTo(0f)
    // pullPx scende sotto thresholdPx causando il flip di pastThreshold: se pastThreshold
    // fosse una key di LE2, la coroutine verrebbe cancellata prima di chiamare
    // onPullToOpenNotepad. Con LE2 keyed solo su fingerDown, animateTo gira indisturbato.
    val pastThreshold = pullPx.value >= thresholdPx

    // LE1: arm sequence durante il pull. Non tocca isArmed quando !fingerDown (lo fa LE2).
    LaunchedEffect(pastThreshold, fingerDown) {
        when {
            pastThreshold && fingerDown -> {
                delay(holdDurationMs)
                if (pullPx.value >= thresholdPx && fingerDown) {
                    isArmed = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
            !pastThreshold && fingerDown -> {
                isArmed = false
            }
        }
    }

    // LE2: snap-back + trigger. Keyed SOLO su fingerDown → non cancellato dai cambi
    // di pastThreshold durante l'animazione spring che riporta pullPx a 0.
    LaunchedEffect(fingerDown) {
        if (!fingerDown && pullPx.value > 0f) {
            val wasArmed = isArmed
            isArmed = false
            if (wasArmed) onPullToOpenNotepad()
            pullPx.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    // Delay show + immediate hide per l'indicatore di pull
    val pullPastTrigger = pullPx.value > triggerShowPx
    LaunchedEffect(fingerDown, pullPastTrigger) {
        if (!fingerDown) {
            indicatorVisible = false
        } else if (pullPastTrigger) {
            delay(showDelayMs)
            if (fingerDown && pullPx.value > triggerShowPx) {
                indicatorVisible = true
            }
        }
    }

    // ── Dati pagina ──────────────────────────────────────────────────────────

    // Ogni pagina carica autonomamente le proprie task dalla propria data.
    // Le pagine adiacenti nel pager appaiono gia' popolate durante lo swipe.
    val tasksFlow = remember(date) { dayViewModel.tasksForDateFlow(date) }
    val tasks by tasksFlow.collectAsState(initial = emptyList())

    // Occorrenze virtuali da template ricorrenti — sezione read-only sotto le righe principali
    val virtualFlow = remember(date) { dayViewModel.virtualEventsForDateFlow(date) }
    val virtualEvents by virtualFlow.collectAsState(initial = emptyList())

    // Festività + eventi utente — sezione EVENTI in cima
    val eventFlow = remember(date) { dayViewModel.eventsForDateFlow(date) }
    val eventOccurrences by eventFlow.collectAsState(initial = emptyList())

    // Mappa rowIndex -> TaskEntity per accesso rapido
    val taskMap = tasks.associateBy { it.orderIndex }

    // Numero totale di righe: 3 fasce × separatorInterval + righe extra
    val totalRows = separatorInterval * 3 + extraRows

    // Posizione dei 2 separatori: dividono la pagina in 3 fasce uguali
    val separator1 = separatorInterval
    val separator2 = separatorInterval * 2

    // Stato del drag&drop a long-press
    var draggedTaskId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(density) { 36.dp.toPx() }

    // ── Layout ───────────────────────────────────────────────────────────────
    // Struttura: Box radice → Column { PullToRevealHeader, Box interno { lista + canvas } }
    // Il PullToRevealHeader si espande spingendo giù il Box interno. Il DrawingCanvas
    // usa matchParentSize del Box interno e si adatta automaticamente al suo spazio.
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {

            PullToRevealHeader(
                heightPx = pullPx.value,
                progress = (pullPx.value / thresholdPx).coerceIn(0f, 1f),
                isArmed = isArmed,
                visible = indicatorVisible
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                var skipConfirmEvent by remember { mutableStateOf<DayEvent?>(null) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(pressObserver)
                        .nestedScroll(connection)
                        .verticalScroll(scrollState)
                ) {
                    // ── Sezione EVENTI (festività + eventi utente) ───────────────
                    EventSection(
                        occurrences = eventOccurrences,
                        onEmptyRowClick = onAddEvent,
                        onEventClick = onEditEvent,
                        onSkipOccurrence = { dayViewModel.skipEventOccurrence(it) },
                        onDeleteEvent = { occ -> occ.event?.let { dayViewModel.deleteEvent(it) } }
                    )
                    androidx.compose.material3.HorizontalDivider(
                        thickness = 1.dp,
                        color = if (isDark) com.agenda.ui.theme.SeparatorDark else com.agenda.ui.theme.SeparatorLight
                    )

                    for (rowIndex in 0 until totalRows) {
                        // Separatore 1: fascia mattina (blu temizzato)
                        if (rowIndex == separator1) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 46.dp),
                                thickness = 1.5.dp,
                                color = morningColor
                            )
                        }

                        // Separatore 2: fascia sera (ambra temizzata)
                        if (rowIndex == separator2) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 46.dp),
                                thickness = 1.5.dp,
                                color = eveningColor
                            )
                        }

                        val task = taskMap[rowIndex]
                        val isEditing = editingRowIndex == rowIndex
                        val isThisRowDragged = task != null && draggedTaskId == task.id

                        // zIndex: la riga in trascinamento sale sopra le altre — evita che le
                        // righe successive (disegnate dopo nella Column) la coprano quando si
                        // muove verticalmente.
                        Box(modifier = Modifier.zIndex(if (isThisRowDragged) 1f else 0f)) {
                            // Linea orizzontale sottile — colore da tema
                            HorizontalDivider(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 46.dp),
                                thickness = 0.5.dp,
                                color = rowSeparatorColor
                            )

                            TaskRow(
                                task = task,
                                rowIndex = rowIndex,
                                isEditing = isEditing,
                                editText = if (isEditing) editText else "",
                                onStartEdit = onStartEdit,
                                onTextChange = onTextChange,
                                onDoneEditing = onDoneEditing,
                                onFocusLost = onFocusLost,
                                onCheckboxToggle = { t ->
                                    if (t.isCompleted) {
                                        // Toggle: da "fatta" a "da fare" — nessuna snackbar
                                        dayViewModel.uncompleteTask(t.id)
                                    } else {
                                        // Da "da fare" a "fatta" con snackbar di annullo
                                        dayViewModel.completeTask(t.id)
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = "Completata",
                                                actionLabel = "Annulla",
                                                duration = SnackbarDuration.Short,
                                                withDismissAction = true
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                dayViewModel.uncompleteTask(t.id)
                                            }
                                        }
                                    }
                                },
                                onTimeZoneTap = onTimeZoneTap,
                                currentTextSize = currentTextSize,
                                currentTextColor = currentTextColor,
                                currentEmoji = currentEmoji,
                                isBeingDragged = isThisRowDragged,
                                dragOffsetY = if (isThisRowDragged) dragOffsetY else 0f,
                                onDragStart = {
                                    if (task != null) {
                                        draggedTaskId = task.id
                                        dragOffsetY = 0f
                                    }
                                },
                                onDrag = { dy -> dragOffsetY += dy },
                                onDragEnd = {
                                    // Snap: converte il delta in numero di righe e clampa al range valido.
                                    val rowsMoved = (dragOffsetY / rowHeightPx).roundToInt()
                                    if (task != null && rowsMoved != 0) {
                                        val targetRow = (rowIndex + rowsMoved).coerceIn(0, totalRows - 1)
                                        dayViewModel.moveTaskToRow(task, targetRow)
                                    }
                                    draggedTaskId = null
                                    dragOffsetY = 0f
                                }
                            )
                        }
                    }
                    // ── Sezione ricorrenze (solo se presenti) ────────────────────
                    if (virtualEvents.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 46.dp),
                            thickness = 0.5.dp,
                            color = if (isDark) SeparatorDark else SeparatorLight
                        )
                        Text(
                            text = "RICORRENZE",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 50.dp, top = 4.dp, bottom = 2.dp)
                        )
                        virtualEvents.forEach { event ->
                            VirtualOccurrenceRow(
                                event = event,
                                onCheckboxToggle = { dayViewModel.toggleVirtualCompletion(it) },
                                onLongPress = { skipConfirmEvent = it }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    // Dialog conferma "Salta occorrenza"
                    skipConfirmEvent?.let { ev ->
                        AlertDialog(
                            onDismissRequest = { skipConfirmEvent = null },
                            title = { Text("Salta occorrenza") },
                            text = { Text("Vuoi saltare questa occorrenza? Puoi modificare la ricorrenza completa dal giorno originale.") },
                            confirmButton = {
                                TextButton(onClick = {
                                    dayViewModel.skipOccurrence(ev)
                                    skipConfirmEvent = null
                                }) { Text("Salta") }
                            },
                            dismissButton = {
                                TextButton(onClick = { skipConfirmEvent = null }) { Text("Annulla") }
                            }
                        )
                    }
                }

                // Canvas S Pen — figlio del Box interno, si muove con la lista durante
                // lo swipe. Usa graphicsLayer per tradurre -scrollState senza invalidare
                // il Canvas ad ogni pixel.
                DrawingCanvas(
                    date = date,
                    scrollState = scrollState,
                    viewModel = drawingViewModel,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}
