package com.agenda.ui.notepad

import androidx.compose.foundation.clickable
import com.agenda.ui.theme.isAppDark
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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agenda.data.model.GlobalNoteEntity
import com.agenda.ui.components.CheckboxAnimated
import com.agenda.ui.theme.TaskGreen
import com.agenda.ui.theme.TaskGreenDark
import com.agenda.ui.theme.TaskOrange
import com.agenda.ui.theme.TaskOrangeDark
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import com.agenda.ui.theme.TaskTextStyles

@Composable
fun NotepadRow(
    note: GlobalNoteEntity?,
    rowIndex: Int,
    isEditing: Boolean,
    editText: String,
    onStartEdit: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onDoneEditing: () -> Unit,
    onFocusLost: (Int) -> Unit,
    onCheckboxToggle: (GlobalNoteEntity) -> Unit,
    currentTextSize: Int,
    currentTextColor: Int,
    currentEmoji: String?,
    modifier: Modifier = Modifier
) {
    val isDark = isAppDark()
    val isCompleted = note?.isCompleted == true
    val redColor = if (isDark) TaskRedDark else TaskRed
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    val effectiveTextSize = if (isEditing) currentTextSize else (note?.textSize ?: currentTextSize)
    val effectiveTextColor = if (isEditing) currentTextColor else (note?.textColor ?: currentTextColor)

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
            .then(
                if (note == null && !isEditing) {
                    Modifier.clickable { onStartEdit(rowIndex) }
                } else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(16.dp))

        if (note != null || isEditing) {
            CheckboxAnimated(
                isCompleted = note?.isCompleted ?: false,
                onToggle = { if (note != null) onCheckboxToggle(note) },
                size = if (note?.parentNoteId != null) 18.dp else 22.dp
            )

            Spacer(modifier = Modifier.width(8.dp))

            if (note?.parentNoteId != null) {
                Spacer(modifier = Modifier.width(24.dp))
            }

            val emoji = if (isEditing) currentEmoji else note?.emoji
            if (emoji != null) {
                Text(text = emoji, modifier = Modifier.padding(end = 4.dp))
            }

            if (isEditing) {
                val focusRequester = remember { FocusRequester() }
                var hasEverFocused by remember { mutableStateOf(false) }

                BasicTextField(
                    value = editText,
                    onValueChange = onTextChange,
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
                                onFocusLost(rowIndex)
                            }
                        }
                )

                LaunchedEffect(Unit) { focusRequester.requestFocus() }
            } else if (note != null) {
                // Auto-shrink: se il testo va su due righe, riduci di 1sp (max -2sp)
                var shrinkSp by remember(note.id, note.text, textStyle.fontSize) {
                    mutableIntStateOf(0)
                }
                val displayStyle = remember(textStyle, shrinkSp) {
                    if (shrinkSp == 0) textStyle
                    else textStyle.copy(
                        fontSize = (textStyle.fontSize.value - shrinkSp).coerceAtLeast(1f).sp
                    )
                }

                Text(
                    text = note.text,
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
