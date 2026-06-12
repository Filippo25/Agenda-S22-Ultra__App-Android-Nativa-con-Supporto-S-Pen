package com.agenda.ui.dayview

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import com.agenda.ui.theme.isAppDark
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agenda.data.model.TaskEntity
import com.agenda.ui.components.CheckboxAnimated
import com.agenda.ui.theme.RedLine
import com.agenda.ui.theme.RedLineDark
import com.agenda.ui.theme.TaskGreen
import com.agenda.ui.theme.TaskGreenDark
import com.agenda.ui.theme.TaskOrange
import com.agenda.ui.theme.TaskOrangeDark
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import com.agenda.ui.theme.TaskTextStyles

@Composable
fun TaskRow(
    task: TaskEntity?,
    rowIndex: Int,
    isEditing: Boolean,
    editText: String,
    onStartEdit: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onDoneEditing: () -> Unit,
    onFocusLost: (Int) -> Unit,
    onCheckboxToggle: (TaskEntity) -> Unit,
    onTimeZoneTap: (Int) -> Unit,
    currentTextSize: Int,
    currentTextColor: Int,
    currentEmoji: String?,
    isBeingDragged: Boolean = false,
    dragOffsetY: Float = 0f,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isAppDark()
    val isCompleted = task?.isCompleted == true
    val redColor = if (isDark) TaskRedDark else TaskRed
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    // Usa i valori dall'editingState durante l'editing per feedback visivo immediato
    val effectiveTextSize = if (isEditing) currentTextSize else (task?.textSize ?: currentTextSize)
    val effectiveTextColor = if (isEditing) currentTextColor else (task?.textColor ?: currentTextColor)

    val textStyle = TaskTextStyles.forSize(effectiveTextSize).let { style ->
        val baseColor = when (effectiveTextColor) {
            1 -> if (isDark) TaskGreenDark else TaskGreen
            2 -> if (isDark) TaskOrangeDark else TaskOrange
            3 -> if (isDark) TaskRedDark else TaskRed
            else -> MaterialTheme.colorScheme.onSurface
        }
        val color = if (isCompleted) Color.White.copy(alpha = 0.5f) else baseColor
        style.copy(color = color)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .graphicsLayer {
                translationY = dragOffsetY
                alpha = if (isBeingDragged) 0.92f else 1f
            }
            .then(
                if (task != null && !isEditing) {
                    Modifier.pointerInput(task.id, isEditing) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { onDragStart() },
                            onDrag = { _, dragAmount -> onDrag(dragAmount.y) },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() }
                        )
                    }
                } else Modifier
            )
            .then(
                if (isBeingDragged) {
                    Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                } else Modifier
            )
            .then(
                if (task == null && !isEditing) {
                    Modifier.clickable { onStartEdit(rowIndex) }
                } else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Zona orario (tappabile per promemoria)
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(36.dp)
                .clickable(enabled = task != null) { onTimeZoneTap(rowIndex) },
            contentAlignment = Alignment.Center
        ) {
            when {
                task?.reminderTime != null -> {
                    Text(
                        text = task.reminderTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                task != null -> {
                    // "+" con alpha più alta per affordance più chiara
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
            }
        }

        // Linea rossa verticale — variante per tema
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(36.dp)
                .background(if (isDark) RedLineDark else RedLine)
        )

        Spacer(modifier = Modifier.width(8.dp))

        // Contenuto task
        if (task != null || isEditing) {
            // Checkbox — toggle bidirezionale: se completata torna "da fare",
            // altrimenti la marca come completata (con Snackbar di annullo gestito a monte).
            CheckboxAnimated(
                isCompleted = task?.isCompleted ?: false,
                onToggle = {
                    if (task != null) {
                        onCheckboxToggle(task)
                    }
                },
                size = if (task?.parentTaskId != null) 18.dp else 22.dp
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Sotto-impegno: indentazione extra
            if (task?.parentTaskId != null) {
                Spacer(modifier = Modifier.width(24.dp))
            }

            // Durante editing usa currentEmoji (editingState) per feedback immediato
            val emoji = if (isEditing) currentEmoji else task?.emoji
            if (emoji != null) {
                Text(
                    text = emoji,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }

            // Campo testo
            if (isEditing) {
                val focusRequester = remember { FocusRequester() }
                // Traccia se il focus e' gia' stato acquisito almeno una volta.
                // Evita di reagire al callback iniziale di onFocusChanged (isFocused=false)
                // che si verifica PRIMA che requestFocus() completi, causando la chiusura
                // prematura del campo.
                var hasEverFocused by remember { mutableStateOf(false) }

                // TextFieldValue inizializzato con cursore in fondo al testo esistente.
                // Permette di posizionare il cursore alla fine quando si apre una task già scritta.
                var textFieldValue by remember {
                    mutableStateOf(
                        TextFieldValue(text = editText, selection = TextRange(editText.length))
                    )
                }

                // Sincronizza con cambiamenti esterni (undo/redo): aggiorna solo se il testo è cambiato
                LaunchedEffect(editText) {
                    if (textFieldValue.text != editText) {
                        textFieldValue = TextFieldValue(
                            text = editText,
                            selection = TextRange(editText.length)
                        )
                    }
                }

                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { newValue ->
                        textFieldValue = newValue
                        onTextChange(newValue.text)
                    },
                    textStyle = textStyle,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onDoneEditing() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                hasEverFocused = true
                            } else if (hasEverFocused) {
                                // Focus perso DOPO averlo acquisito -> vera perdita
                                onFocusLost(rowIndex)
                            }
                        }
                )

                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }
            } else if (task != null) {
                // Auto-shrink: se il testo va su due righe, riduci di 1sp (max -2sp)
                // Reset quando cambia il testo o la dimensione base.
                var shrinkSp by remember(task.id, task.text, textStyle.fontSize) {
                    mutableIntStateOf(0)
                }
                val displayStyle = remember(textStyle, shrinkSp) {
                    if (shrinkSp == 0) textStyle
                    else textStyle.copy(
                        fontSize = (textStyle.fontSize.value - shrinkSp).coerceAtLeast(1f).sp
                    )
                }

                Text(
                    text = task.text,
                    style = displayStyle,
                    onTextLayout = { result ->
                        textLayout = result
                        if (result.lineCount > 1 && shrinkSp < 2) {
                            shrinkSp += 1
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onStartEdit(rowIndex) }
                        .drawWithContent {
                            drawContent()
                            if (isCompleted) {
                                textLayout?.let { result ->
                                    val strokePx = 2.dp.toPx()
                                    for (i in 0 until result.lineCount) {
                                        val midY = (result.getLineTop(i) + result.getLineBottom(i)) / 2f
                                        drawLine(
                                            color = redColor,
                                            start = Offset(result.getLineLeft(i), midY),
                                            end = Offset(result.getLineRight(i), midY),
                                            strokeWidth = strokePx
                                        )
                                    }
                                }
                            }
                        }
                )
            }
        }
    }
}
