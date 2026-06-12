package com.agenda.ui.dayview

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agenda.data.recurrence.DayEvent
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
import com.agenda.ui.theme.isAppDark

@Composable
fun VirtualOccurrenceRow(
    event: DayEvent,
    onCheckboxToggle: (DayEvent) -> Unit,
    onLongPress: (DayEvent) -> Unit
) {
    val context = LocalContext.current
    val isDark = isAppDark()
    val isCompleted = event.effectiveIsCompleted

    val textColor = when (event.task.textColor) {
        1 -> if (isDark) TaskGreenDark else TaskGreen
        2 -> if (isDark) TaskOrangeDark else TaskOrange
        3 -> if (isDark) TaskRedDark else TaskRed
        else -> MaterialTheme.colorScheme.onSurface
    }

    val textStyle = TaskTextStyles.forSize(event.task.textSize).copy(color = textColor)

    val displayText = buildString {
        event.task.emoji?.let { append(it); append(" ") }
        append(event.task.text)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .alpha(if (isCompleted) 0.5f else 1f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Zona sinistra: icona ricorrenza (al posto della zona orario)
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Repeat,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            )
        }

        // Linea rossa verticale
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(36.dp)
                .background(if (isDark) RedLineDark else RedLine)
        )

        Spacer(modifier = Modifier.width(8.dp))

        CheckboxAnimated(
            isCompleted = isCompleted,
            onToggle = { onCheckboxToggle(event) }
        )

        Spacer(modifier = Modifier.width(8.dp))

        // Testo: tap → toast read-only, long-press → skip dialog
        Text(
            text = displayText,
            style = textStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
                .pointerInput(event.task.id) {
                    detectTapGestures(
                        onTap = {
                            Toast.makeText(
                                context,
                                "Modifica la ricorrenza dal giorno originale",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onLongPress = { onLongPress(event) }
                    )
                }
        )
    }
}
