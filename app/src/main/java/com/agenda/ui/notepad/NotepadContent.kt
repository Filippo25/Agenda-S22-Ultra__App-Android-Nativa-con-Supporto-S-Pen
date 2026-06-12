package com.agenda.ui.notepad

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.agenda.data.model.GlobalNoteEntity
import com.agenda.ui.theme.SeparatorDark
import com.agenda.ui.theme.SeparatorLight
import com.agenda.ui.theme.isAppDark
import kotlinx.coroutines.launch

@Composable
fun NotepadContent(
    totalRows: Int,
    notepadViewModel: NotepadViewModel,
    notepadDrawingViewModel: NotepadDrawingViewModel,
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
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val isDark = isAppDark()
    val rowSeparatorColor = if (isDark) SeparatorDark else SeparatorLight

    val notes by notepadViewModel.notes.collectAsState()
    val noteMap = notes.associateBy { it.orderIndex }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            for (rowIndex in 0 until totalRows) {
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
                    thickness = 0.5.dp,
                    color = rowSeparatorColor
                )

                val note = noteMap[rowIndex]
                val isEditing = editingRowIndex == rowIndex

                NotepadRow(
                    note = note,
                    rowIndex = rowIndex,
                    isEditing = isEditing,
                    editText = if (isEditing) editText else "",
                    onStartEdit = onStartEdit,
                    onTextChange = onTextChange,
                    onDoneEditing = onDoneEditing,
                    onFocusLost = onFocusLost,
                    onCheckboxToggle = { n: GlobalNoteEntity ->
                        if (!n.isCompleted) {
                            notepadViewModel.deleteNote(n)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Nota eliminata",
                                    actionLabel = "Annulla",
                                    duration = SnackbarDuration.Short,
                                    withDismissAction = true
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    notepadViewModel.restoreNote(n)
                                }
                            }
                        }
                    },
                    currentTextSize = currentTextSize,
                    currentTextColor = currentTextColor,
                    currentEmoji = currentEmoji
                )
            }
        }

        NotepadDrawingCanvas(
            scrollState = scrollState,
            viewModel = notepadDrawingViewModel,
            modifier = Modifier.matchParentSize()
        )
    }
}
