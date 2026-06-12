package com.agenda.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.agenda.ui.theme.tonalBorderColor
import com.agenda.ui.theme.appBackgroundBrush
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agenda.ui.theme.ButtonShape
import com.agenda.ui.theme.TaskGreen
import com.agenda.ui.theme.TaskGreenDark
import com.agenda.ui.theme.TaskOrange
import com.agenda.ui.theme.TaskOrangeDark
import com.agenda.ui.theme.TaskRed
import com.agenda.ui.theme.TaskRedDark
import com.agenda.ui.theme.isAppDark

@Composable
fun MultifunctionToolbar(
    currentTextSize: Int,
    currentTextColor: Int,
    currentEmoji: String?,
    canUndo: Boolean,
    canRedo: Boolean,
    onTextSizeChange: (Int) -> Unit,
    onTextColorChange: (Int) -> Unit,
    onEmojiPick: () -> Unit,
    onEmojiRemove: () -> Unit,
    onSubTask: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, tonalBorderColor())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(appBackgroundBrush())
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {

            // ── Dimensione testo: A1 A2 A3 ──────────────────────────
            listOf(1 to "A1", 2 to "A2", 3 to "A3").forEach { (size, label) ->
                val isSelected = currentTextSize == size
                Box(
                    modifier = Modifier
                        .clip(ButtonShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else Color.Transparent
                        )
                        .clickable { onTextSizeChange(size) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = when (size) {
                            1 -> 11.sp
                            3 -> 15.sp
                            else -> 13.sp
                        },
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ToolbarDivider()

            // ── Colore testo ─────────────────────────────────────────
            val isDark = isAppDark()
            val colors = listOf(
                0 to MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                1 to if (isDark) TaskGreenDark else TaskGreen,
                2 to if (isDark) TaskOrangeDark else TaskOrange,
                3 to if (isDark) TaskRedDark else TaskRed
            )
            colors.forEach { (colorIndex, color) ->
                val isSelected = currentTextColor == colorIndex
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onTextColorChange(colorIndex) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(color)
                            .then(
                                if (isSelected) Modifier.border(
                                    2.dp,
                                    MaterialTheme.colorScheme.primary,
                                    CircleShape
                                ) else Modifier
                            )
                    )
                }
            }

            ToolbarDivider()

            // ── Emoji ────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .then(
                        if (currentEmoji != null)
                            Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                        else Modifier
                    )
                    .clickable { onEmojiPick() },
                contentAlignment = Alignment.Center
            ) {
                if (currentEmoji != null) {
                    Text(text = currentEmoji, fontSize = 17.sp)
                } else {
                    Icon(
                        imageVector = Icons.Filled.EmojiEmotions,
                        contentDescription = "Aggiungi emoji",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Rimozione emoji — solo se presente
            if (currentEmoji != null) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f))
                        .clickable { onEmojiRemove() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✕",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            ToolbarDivider()

            // ── Sotto-impegno ────────────────────────────────────────
            ToolbarIconButton(
                icon = Icons.AutoMirrored.Filled.FormatIndentIncrease,
                contentDescription = "Sotto-impegno",
                onClick = onSubTask
            )

            ToolbarDivider()

            // ── Undo / Redo ──────────────────────────────────────────
            ToolbarIconButton(
                icon = Icons.AutoMirrored.Filled.Undo,
                contentDescription = "Annulla",
                enabled = canUndo,
                onClick = onUndo
            )

            ToolbarIconButton(
                icon = Icons.AutoMirrored.Filled.Redo,
                contentDescription = "Ripeti",
                enabled = canRedo,
                onClick = onRedo
            )
        }
    }
}
