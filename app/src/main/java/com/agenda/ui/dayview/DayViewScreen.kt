package com.agenda.ui.dayview

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.agenda.ui.theme.isAppDark
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import com.agenda.ui.theme.SuccessLight
import com.agenda.ui.theme.SuccessDark
import com.agenda.ui.theme.WarningLight
import com.agenda.ui.theme.WarningDark
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.agenda.notification.ReminderScheduler
import com.agenda.ui.notepad.NotepadScreen
import com.agenda.ui.theme.appBackgroundBrush
import com.agenda.ui.theme.tonalBorderColor
import com.agenda.ui.monthgrid.MonthGridScreen
import com.agenda.ui.components.EmojiPicker
import com.agenda.ui.components.MultifunctionToolbar
import com.agenda.ui.components.WeekdayChips
import com.agenda.ui.drawing.DrawingViewModel
import com.agenda.ui.drawing.PenToolbar
import com.agenda.ui.event.EventPopup
import com.agenda.ui.reminder.ReminderPopup
import com.agenda.ui.settings.SettingsSheet
import com.agenda.ui.settings.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val TOTAL_PAGES = 10000
private const val INITIAL_PAGE = TOTAL_PAGES / 2

@OptIn(kotlinx.coroutines.FlowPreview::class)
@Composable
fun DayViewScreen(
    dayViewModel: DayViewModel = hiltViewModel(),
    drawingViewModel: DrawingViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val today = remember { LocalDate.now() }

    // Stato dal ViewModel
    val selectedDate by dayViewModel.selectedDate.collectAsState()
    val tasks by dayViewModel.tasksForDay.collectAsState()
    val separatorInterval by dayViewModel.separatorInterval.collectAsState()
    val extraRows by dayViewModel.extraRows.collectAsState()
    val editingState by dayViewModel.editingState.collectAsState()
    val canUndo by dayViewModel.canUndo.collectAsState()
    val canRedo by dayViewModel.canRedo.collectAsState()
    val overdueState by dayViewModel.overdueState.collectAsState()
    val showPenToolbar by drawingViewModel.showToolbar.collectAsState()
    val penColor by drawingViewModel.penColor.collectAsState()
    val penThickness by drawingViewModel.penThickness.collectAsState()
    val isEraserMode by drawingViewModel.isEraserMode.collectAsState()

    // UI state (solo dialogs/popups — non editing)
    var showSettings by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var showReminderPopup by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var showNotepad by remember { mutableStateOf(false) }
    var reminderRowIndex by remember { mutableIntStateOf(-1) }
    var showEventPopup by remember { mutableStateOf(false) }
    var editingEventOccurrence by remember { mutableStateOf<com.agenda.data.recurrence.EventOccurrence?>(null) }
    var eventPopupDate by remember { mutableStateOf(selectedDate) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Auto-save debounced per crash protection (800ms di inattivita').
    // collect (non collectLatest): saveCurrentTask() ritorna immediatamente e non
    // deve essere cancellata — la coroutine interna vive nel viewModelScope
    LaunchedEffect(Unit) {
        snapshotFlow { dayViewModel.editingState.value }
            .debounce(800)
            .filter { it.isActive && it.text.isNotBlank() }
            .collect { dayViewModel.saveCurrentTask() }
    }

    // Colore default penna in base al tema
    val isDarkTheme = isAppDark()
    LaunchedEffect(isDarkTheme) {
        drawingViewModel.updateDefaultColor(isDarkTheme)
    }

    // Pager
    val pagerState = rememberPagerState(initialPage = INITIAL_PAGE) { TOTAL_PAGES }

    // Sync pager -> ViewModel (salva editing prima di cambiare giorno)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                dayViewModel.clearEditing()
                val offset = page - INITIAL_PAGE
                val date = today.plusDays(offset.toLong())
                dayViewModel.selectDate(date)
            }
    }

    // Sync ViewModel -> pager (per calendar/chip navigation)
    LaunchedEffect(selectedDate) {
        val targetPage = INITIAL_PAGE + ChronoUnit.DAYS.between(today, selectedDate).toInt()
        if (targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    // Launcher permesso notifiche — usato da onRequestNotificationPermission passato a ReminderPopup.
    // Non auto-lanciato al cold start: i permessi vengono richiesti al primo salvataggio promemoria.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or not */ }

    val onRequestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val onOpenExactAlarmSettings: () -> Unit = {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    // Nascondi toolbar quando tastiera o qualsiasi dialog e' attivo.
    // Un unico LaunchedEffect copre tutti i "blockers" per evitare race condition.
    val anyBlocker = editingState.isActive || showSettings || showCalendar || showReminderPopup || showEmojiPicker || showNotepad
    LaunchedEffect(anyBlocker) {
        if (anyBlocker && showPenToolbar) {
            drawingViewModel.hideToolbar()
        }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMMM yyyy") }

    // ScrollState condiviso: traccia lo scroll di ogni pagina del pager
    val pageScrollStates = remember { mutableMapOf<Int, ScrollState>() }

    // Flag stylus attivo (per disabilitare scroll pager come backup)
    var isStylusActive by remember { mutableStateOf(false) }
    // Traccia se la penna sta disegnando (per spezzare correttamente i tratti)
    var isDrawing by remember { mutableStateOf(false) }
    // Bounds della PenToolbar nel Box parent: quando la penna tocca qui,
    // gli eventi devono propagarsi ai pulsanti (no consume, no draw).
    var toolbarBounds by remember { mutableStateOf<Rect?>(null) }

    // Auto-hide toolbar dopo 5 secondi di inattivita' (penna sollevata, nessun disegno).
    // Dichiarato dopo isStylusActive e isDrawing per evitare forward reference.
    LaunchedEffect(showPenToolbar, isDrawing, isStylusActive) {
        if (showPenToolbar && !isDrawing && !isStylusActive) {
            delay(5_000)
            // Ricontrolla: l'utente potrebbe aver ripreso a disegnare nel frattempo
            if (!isDrawing && !isStylusActive) {
                drawingViewModel.hideToolbar()
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        // Zero insets: gestiamo i padding manualmente per il layout full-screen
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
        ) {
            // Barra superiore — piu' alta per respirare, ospita chip 5-giorni.
            // statusBarsPadding() spinge il contenuto al di sotto della status bar
            // (e del punch-hole), mantenendo leggibili hamburger e chip.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(appBackgroundBrush())
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    drawingViewModel.hideToolbar()
                    showSettings = true
                }) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Impostazioni"
                    )
                }

                WeekdayChips(
                    selectedDate = selectedDate,
                    onDaySelected = {
                        drawingViewModel.hideToolbar()
                        dayViewModel.selectDate(it)
                    },
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = {
                    drawingViewModel.hideToolbar()
                    showCalendar = true
                }) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = "Calendario"
                    )
                }
            }

            HorizontalDivider(color = tonalBorderColor(), thickness = 1.dp)

            // Riga data + pallino-salute arretrati
            val isDark = isAppDark()
            val indicatorColor = when (overdueState.category) {
                OverdueCategory.NONE           -> if (isDark) SuccessDark else SuccessLight
                OverdueCategory.YESTERDAY_ONLY -> if (isDark) WarningDark else WarningLight
                OverdueCategory.OLDER          -> if (isDark) TaskRedDark else TaskRed
            }
            val bodySmall  = MaterialTheme.typography.bodySmall
            val circleSize = with(LocalDensity.current) { bodySmall.fontSize.toDp() }
            // Centro del pallino allineato al centro dell'icona calendario in alto:
            //   Row padding orizzontale = 8dp + metà IconButton (48dp/2) = 32dp dal bordo destro
            val circleEndPadding  = 32.dp - circleSize / 2
            val earliestOverdue   = overdueState.earliestOverdueDate
            val indicatorInteraction = remember { MutableInteractionSource() }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text  = selectedDate.format(dateFormatter),
                    style = bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .padding(end = circleEndPadding)
                        .size(circleSize)
                        .clip(CircleShape)
                        .background(indicatorColor)
                        .clickable(
                            enabled             = earliestOverdue != null,
                            interactionSource   = indicatorInteraction,
                            indication          = null
                        ) { earliestOverdue?.let { dayViewModel.selectDate(it) } }
                )
            }

            // Contenuto giornaliero — Box con intercettore stylus al livello parent
            Box(
                modifier = Modifier
                    .weight(1f)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val stylusChanges = event.changes.filter {
                                    it.type == PointerType.Stylus
                                }
                                if (stylusChanges.isNotEmpty()) {
                                    // Se la penna e' sopra la toolbar, NON consumare gli
                                    // eventi: lascia che raggiungano i pulsanti della toolbar.
                                    val tb = toolbarBounds
                                    val overToolbar = tb != null && stylusChanges.any {
                                        tb.contains(Offset(it.position.x, it.position.y))
                                    }

                                    if (overToolbar) {
                                        // Se stavo disegnando e la penna e' entrata sulla toolbar,
                                        // termina pulitamente il tratto corrente.
                                        if (isDrawing) {
                                            isDrawing = false
                                            val dateStr = today.plusDays(
                                                (pagerState.settledPage - INITIAL_PAGE).toLong()
                                            ).format(DateTimeFormatter.ISO_LOCAL_DATE)
                                            if (!isEraserMode) {
                                                drawingViewModel.finishStroke(dateStr)
                                            }
                                        }
                                        // Disabilita scroll del pager finche' la penna e' a contatto,
                                        // ma NON consumare: gli eventi passano ai pulsanti.
                                        isStylusActive = stylusChanges.any { it.pressed }
                                        continue
                                    }

                                    // Aggiorna isStylusActive in base allo stato pressed:
                                    // true solo mentre la penna tocca lo schermo, false in hover.
                                    // Questo evita che il pager resti bloccato durante il passaggio
                                    // della penna vicino allo schermo senza premere.
                                    isStylusActive = stylusChanges.any { it.pressed }
                                    // Consuma tutti gli eventi stylus — il pager non li vede
                                    stylusChanges.forEach { it.consume() }

                                    // Calcola scroll offset della pagina corrente
                                    val scrollVal = pageScrollStates[pagerState.settledPage]?.value ?: 0
                                    val dateStr = today.plusDays(
                                        (pagerState.settledPage - INITIAL_PAGE).toLong()
                                    ).format(DateTimeFormatter.ISO_LOCAL_DATE)

                                    for (change in stylusChanges) {
                                        val absX = change.position.x
                                        val absY = change.position.y + scrollVal

                                        when {
                                            // Penna tocca lo schermo → nuovo tratto.
                                            // Se la tastiera e' aperta: chiudila e rimuovi il focus
                                            // dal campo di testo prima di avviare il disegno.
                                            change.pressed && !isDrawing -> {
                                                isDrawing = true
                                                // Chiudi tastiera e interrompi editing se attivo
                                                if (dayViewModel.editingState.value.isActive) {
                                                    dayViewModel.finishEdit()
                                                    keyboardController?.hide()
                                                }
                                                // Mostra la toolbar esplicitamente (copre anche il caso gomma)
                                                drawingViewModel.showToolbar()
                                                if (isEraserMode) {
                                                    drawingViewModel.eraseStrokeAt(absX, absY, dateStr)
                                                } else {
                                                    drawingViewModel.startStroke(absX, absY)
                                                }
                                            }
                                            // Penna in movimento → continua tratto
                                            change.pressed && isDrawing -> {
                                                if (isEraserMode) {
                                                    drawingViewModel.eraseStrokeAt(absX, absY, dateStr)
                                                } else {
                                                    drawingViewModel.addPoint(absX, absY)
                                                }
                                            }
                                            // Penna sollevata → termina tratto
                                            !change.pressed && isDrawing -> {
                                                isDrawing = false
                                                if (isEraserMode) {
                                                    // La gomma resta attiva finche' la penna tocca:
                                                    // alla pen-up torna automaticamente allo strumento Penna.
                                                    drawingViewModel.setEraserMode(false)
                                                } else {
                                                    drawingViewModel.finishStroke(dateStr)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // Nessun evento stylus: se stavo disegnando, termina il tratto
                                    if (isDrawing) {
                                        isDrawing = false
                                        val dateStr = today.plusDays(
                                            (pagerState.settledPage - INITIAL_PAGE).toLong()
                                        ).format(DateTimeFormatter.ISO_LOCAL_DATE)
                                        if (isEraserMode) {
                                            drawingViewModel.setEraserMode(false)
                                        } else {
                                            drawingViewModel.finishStroke(dateStr)
                                        }
                                    }
                                    isStylusActive = false
                                }
                            }
                        }
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isStylusActive,
                    // Pre-componi le pagine adiacenti per rendering pronto durante lo swipe
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val pageDate = today.plusDays((page - INITIAL_PAGE).toLong())
                    val scrollState = rememberScrollState().also {
                        pageScrollStates[page] = it
                    }
                    val isCurrentPage = pageDate == selectedDate

                    DayContent(
                        date = pageDate,
                        separatorInterval = separatorInterval,
                        extraRows = extraRows,
                        dayViewModel = dayViewModel,
                        drawingViewModel = drawingViewModel,
                        snackbarHostState = snackbarHostState,
                        scrollState = scrollState,
                        editingRowIndex = if (isCurrentPage) editingState.rowIndex else -1,
                        editText = editingState.text,
                        currentTextSize = editingState.textSize,
                        currentTextColor = editingState.textColor,
                        currentEmoji = editingState.emoji,
                        onStartEdit = { rowIndex -> dayViewModel.startEdit(rowIndex) },
                        onTextChange = { newText -> dayViewModel.updateEditText(newText) },
                        onDoneEditing = {
                            // Nessun auto-popup orario: l'utente apre ReminderPopup
                            // manualmente toccando la zona orario di fianco alla task.
                            dayViewModel.finishEdit()
                        },
                        onFocusLost = { lostRowIndex ->
                            dayViewModel.handleFocusLost(lostRowIndex)
                        },
                        onTimeZoneTap = { rowIndex ->
                            // Chiudi tastiera/editing prima di aprire il popup
                            // per evitare conflitti di focus tra BasicTextField e Dialog
                            if (dayViewModel.editingState.value.isActive) {
                                dayViewModel.finishEdit()
                                keyboardController?.hide()
                            }
                            reminderRowIndex = rowIndex
                            val task = tasks.find { it.orderIndex == rowIndex }
                            if (task != null) {
                                showReminderPopup = true
                            }
                        },
                        onAddEvent = {
                            eventPopupDate = pageDate
                            editingEventOccurrence = null
                            showEventPopup = true
                        },
                        onEditEvent = { occ ->
                            eventPopupDate = pageDate
                            editingEventOccurrence = occ
                            showEventPopup = true
                        },
                        onPullToOpenNotepad = { showNotepad = true }
                    )
                }

                // PenToolbar flottante in basso — animazione via graphicsLayer (evita overload ColumnScope.AnimatedVisibility)
                val toolbarAlpha by animateFloatAsState(
                    targetValue = if (showPenToolbar) 1f else 0f,
                    animationSpec = tween(if (showPenToolbar) 200 else 160),
                    label = "toolbarAlpha"
                )
                if (showPenToolbar || toolbarAlpha > 0.01f) {
                    PenToolbar(
                        currentColor = penColor,
                        currentThickness = penThickness,
                        isEraserMode = isEraserMode,
                        onColorChange = {
                            drawingViewModel.setPenColor(it)
                            drawingViewModel.setEraserMode(false)
                        },
                        onThicknessChange = { drawingViewModel.setPenThickness(it) },
                        onEraserToggle = { drawingViewModel.toggleEraser() },
                        onUndo = { drawingViewModel.undo(selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)) },
                        onRedo = { drawingViewModel.redo() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .graphicsLayer { alpha = toolbarAlpha }
                            .onGloballyPositioned { coords ->
                                toolbarBounds = if (showPenToolbar) coords.boundsInParent() else null
                            }
                    )
                } else {
                    LaunchedEffect(Unit) { toolbarBounds = null }
                }
            }

            // Barra multifunzione sopra la tastiera
            if (editingState.isActive) {
                MultifunctionToolbar(
                    currentTextSize = editingState.textSize,
                    currentTextColor = editingState.textColor,
                    currentEmoji = editingState.emoji,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onTextSizeChange = { dayViewModel.updateEditTextSize(it) },
                    onTextColorChange = { dayViewModel.updateEditTextColor(it) },
                    onEmojiPick = { showEmojiPicker = true },
                    onEmojiRemove = {
                        dayViewModel.updateEditEmoji(null)
                        dayViewModel.saveCurrentTask()
                    },
                    onSubTask = { dayViewModel.makeSubTask() },
                    onUndo = { dayViewModel.undo() },
                    onRedo = { dayViewModel.redo() }
                )
            }
        }
    }

    // Calendario full-screen overlay (sopra lo Scaffold, dentro il Box esterno)
    if (showCalendar) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            MonthGridScreen(
                selectedDate = selectedDate,
                onDateSelected = { dayViewModel.selectDate(it); showCalendar = false },
                onDismiss = { showCalendar = false }
            )
        }
    }
    } // chiude Box esterno

    // Dialogs e popups

    if (showSettings) {
        SettingsSheet(
            viewModel = settingsViewModel,
            onDismiss = { showSettings = false }
        )
    }

    if (showReminderPopup) {
        val task = tasks.find { it.orderIndex == reminderRowIndex }
        // Parsing difensivo di reminderTime: se non e' nel formato "HH:MM" esatto,
        // passa stringhe vuote al popup. Evita che stringhe malformate (":" , "14",
        // "14:30:00") propaghino uno stato corrotto nel ReminderPopup.
        val (initHours, initMinutes) = remember(task?.reminderTime) {
            val rt = task?.reminderTime
            if (rt != null && rt.matches(Regex("""\d{2}:\d{2}"""))) {
                val parts = rt.split(":")
                parts[0] to parts[1]
            } else {
                "" to ""
            }
        }
        ReminderPopup(
            initialHours = initHours,
            initialMinutes = initMinutes,
            initialOffsets = task?.effectiveOffsets() ?: emptyList(),
            onConfirm = { hours, minutes, offsets ->
                if (task != null) {
                    if (hours == null || minutes == null) {
                        dayViewModel.clearReminder(task)
                    } else {
                        val updated = task.copy(
                            reminderTime = "$hours:$minutes",
                            reminderOffset = offsets.firstOrNull(),
                            reminderOffsets = com.agenda.data.model.TaskEntity.offsetsToCsv(offsets)
                        )
                        dayViewModel.updateTask(updated)
                    }
                }
            },
            onDismiss = { showReminderPopup = false },
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings
        )
    }

    if (showEmojiPicker) {
        EmojiPicker(
            onEmojiSelected = { emoji ->
                dayViewModel.updateEditEmoji(emoji)
            },
            onDismiss = { showEmojiPicker = false }
        )
    }

    if (showNotepad) {
        Dialog(
            onDismissRequest = { showNotepad = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = false,
                decorFitsSystemWindows = false
            )
        ) {
            NotepadScreen(onBack = { showNotepad = false })
        }
    }

    if (showEventPopup) {
        EventPopup(
            initialDate = eventPopupDate,
            existingOccurrence = editingEventOccurrence,
            onConfirm = { entity ->
                dayViewModel.upsertEvent(entity)
            },
            onDelete = if (editingEventOccurrence?.event != null) {
                { editingEventOccurrence?.event?.let { dayViewModel.deleteEvent(it) } }
            } else null,
            onDismiss = { showEventPopup = false; editingEventOccurrence = null }
        )
    }
}
