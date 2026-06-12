package com.agenda.ui.notepad

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.agenda.ui.components.EmojiPicker
import com.agenda.ui.components.MultifunctionToolbar
import com.agenda.ui.drawing.PenToolbar
import com.agenda.ui.theme.appBackgroundBrush
import com.agenda.ui.theme.isAppDark
import com.agenda.ui.theme.tonalBorderColor
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter

@OptIn(kotlinx.coroutines.FlowPreview::class)
@Composable
fun NotepadScreen(
    onBack: () -> Unit,
    notepadViewModel: NotepadViewModel = hiltViewModel(),
    notepadDrawingViewModel: NotepadDrawingViewModel = hiltViewModel()
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    val editingState by notepadViewModel.editingState.collectAsState()
    val canUndo by notepadViewModel.canUndo.collectAsState()
    val canRedo by notepadViewModel.canRedo.collectAsState()
    val separatorInterval by notepadViewModel.separatorInterval.collectAsState()
    val extraRows by notepadViewModel.extraRows.collectAsState()
    val totalRows = separatorInterval * 3 + extraRows

    val showPenToolbar by notepadDrawingViewModel.showToolbar.collectAsState()
    val penColor by notepadDrawingViewModel.penColor.collectAsState()
    val penThickness by notepadDrawingViewModel.penThickness.collectAsState()
    val isEraserMode by notepadDrawingViewModel.isEraserMode.collectAsState()

    var showEmojiPicker by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState: ScrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        snapshotFlow { notepadViewModel.editingState.value }
            .debounce(800)
            .filter { it.isActive && it.text.isNotBlank() }
            .collect { notepadViewModel.saveCurrentNote() }
    }

    val isDarkTheme = isAppDark()
    LaunchedEffect(isDarkTheme) {
        notepadDrawingViewModel.updateDefaultColor(isDarkTheme)
    }

    val anyBlocker = editingState.isActive || showEmojiPicker
    LaunchedEffect(anyBlocker) {
        if (anyBlocker && showPenToolbar) notepadDrawingViewModel.hideToolbar()
    }

    var isStylusActive by remember { mutableStateOf(false) }
    var isDrawing by remember { mutableStateOf(false) }
    var toolbarBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(showPenToolbar, isDrawing, isStylusActive) {
        if (showPenToolbar && !isDrawing && !isStylusActive) {
            kotlinx.coroutines.delay(5_000)
            if (!isDrawing && !isStylusActive) notepadDrawingViewModel.hideToolbar()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
        ) {
            // Barra superiore con solo il tasto Indietro
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(appBackgroundBrush())
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    notepadDrawingViewModel.hideToolbar()
                    notepadViewModel.clearEditing()
                    onBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Indietro"
                    )
                }

                Text(
                    text = "Note",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            HorizontalDivider(color = tonalBorderColor(), thickness = 1.dp)

            // Area contenuto con intercettore stylus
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
                                    val tb = toolbarBounds
                                    val overToolbar = tb != null && stylusChanges.any {
                                        tb.contains(Offset(it.position.x, it.position.y))
                                    }

                                    if (overToolbar) {
                                        if (isDrawing) {
                                            isDrawing = false
                                            if (!isEraserMode) notepadDrawingViewModel.finishStroke()
                                        }
                                        isStylusActive = stylusChanges.any { it.pressed }
                                        continue
                                    }

                                    isStylusActive = stylusChanges.any { it.pressed }
                                    stylusChanges.forEach { it.consume() }

                                    val scrollVal = scrollState.value

                                    for (change in stylusChanges) {
                                        val absX = change.position.x
                                        val absY = change.position.y + scrollVal

                                        when {
                                            change.pressed && !isDrawing -> {
                                                isDrawing = true
                                                if (notepadViewModel.editingState.value.isActive) {
                                                    notepadViewModel.finishEdit()
                                                    keyboardController?.hide()
                                                }
                                                notepadDrawingViewModel.showToolbar()
                                                if (isEraserMode) {
                                                    notepadDrawingViewModel.eraseStrokeAt(absX, absY)
                                                } else {
                                                    notepadDrawingViewModel.startStroke(absX, absY)
                                                }
                                            }
                                            change.pressed && isDrawing -> {
                                                if (isEraserMode) {
                                                    notepadDrawingViewModel.eraseStrokeAt(absX, absY)
                                                } else {
                                                    notepadDrawingViewModel.addPoint(absX, absY)
                                                }
                                            }
                                            !change.pressed && isDrawing -> {
                                                isDrawing = false
                                                if (isEraserMode) {
                                                    notepadDrawingViewModel.setEraserMode(false)
                                                } else {
                                                    notepadDrawingViewModel.finishStroke()
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    if (isDrawing) {
                                        isDrawing = false
                                        if (isEraserMode) {
                                            notepadDrawingViewModel.setEraserMode(false)
                                        } else {
                                            notepadDrawingViewModel.finishStroke()
                                        }
                                    }
                                    isStylusActive = false
                                }
                            }
                        }
                    }
            ) {
                NotepadContent(
                    totalRows = totalRows,
                    notepadViewModel = notepadViewModel,
                    notepadDrawingViewModel = notepadDrawingViewModel,
                    snackbarHostState = snackbarHostState,
                    scrollState = scrollState,
                    editingRowIndex = editingState.rowIndex,
                    editText = editingState.text,
                    currentTextSize = editingState.textSize,
                    currentTextColor = editingState.textColor,
                    currentEmoji = editingState.emoji,
                    onStartEdit = { notepadViewModel.startEdit(it) },
                    onTextChange = { notepadViewModel.updateEditText(it) },
                    onDoneEditing = { notepadViewModel.finishEdit() },
                    onFocusLost = { notepadViewModel.handleFocusLost(it) },
                    modifier = Modifier.fillMaxSize()
                )

                val toolbarAlpha by animateFloatAsState(
                    targetValue = if (showPenToolbar) 1f else 0f,
                    animationSpec = tween(if (showPenToolbar) 200 else 160),
                    label = "notepadToolbarAlpha"
                )
                if (showPenToolbar || toolbarAlpha > 0.01f) {
                    PenToolbar(
                        currentColor = penColor,
                        currentThickness = penThickness,
                        isEraserMode = isEraserMode,
                        onColorChange = {
                            notepadDrawingViewModel.setPenColor(it)
                            notepadDrawingViewModel.setEraserMode(false)
                        },
                        onThicknessChange = { notepadDrawingViewModel.setPenThickness(it) },
                        onEraserToggle = { notepadDrawingViewModel.toggleEraser() },
                        onUndo = { notepadDrawingViewModel.undo() },
                        onRedo = { notepadDrawingViewModel.redo() },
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

            // Barra multifunzione sopra la tastiera — senza reminder (le note non hanno data)
            if (editingState.isActive) {
                MultifunctionToolbar(
                    currentTextSize = editingState.textSize,
                    currentTextColor = editingState.textColor,
                    currentEmoji = editingState.emoji,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onTextSizeChange = { notepadViewModel.updateEditTextSize(it) },
                    onTextColorChange = { notepadViewModel.updateEditTextColor(it) },
                    onEmojiPick = { showEmojiPicker = true },
                    onEmojiRemove = {
                        notepadViewModel.updateEditEmoji(null)
                        notepadViewModel.saveCurrentNote()
                    },
                    onSubTask = { notepadViewModel.makeSubNote() },
                    onUndo = { notepadViewModel.undo() },
                    onRedo = { notepadViewModel.redo() }
                )
            }
        }
    }

    if (showEmojiPicker) {
        EmojiPicker(
            onEmojiSelected = { emoji -> notepadViewModel.updateEditEmoji(emoji) },
            onDismiss = { showEmojiPicker = false }
        )
    }
}
