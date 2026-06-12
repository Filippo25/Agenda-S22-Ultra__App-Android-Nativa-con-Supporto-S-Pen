package com.agenda.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.agenda.ui.theme.DialogShape
import com.agenda.ui.theme.appBackgroundBrush
import com.agenda.ui.theme.tonalBorderColor

val COMMON_EMOJIS = listOf(
    "💼",       // lavoro/valigetta
    "💻",       // computer
    "📞",       // telefono
    "💬",       // chat/messaggio
    "📅",       // calendario/appuntamento
    "🏠",       // casa
    "🛒",       // spesa/carrello
    "🏋️", // palestra
    "🏃",       // corsa
    "☕",             // caffè
    "🍽️", // pasto/ristorante
    "📚",       // studio/libri
    "🎓",       // esame/università
    "💰",       // soldi/pagamento
    "🔧",       // riparazione/manutenzione
    "🚗",       // auto/guidare
    "✈️",       // viaggio/aereo
    "🎉",       // festa/evento
    "💊",       // medicina/pillole
    "📝",       // nota/appunto
    "💡",       // idea/meeting
    "⭐",             // importante
    "⚠️",       // urgente/attenzione
    "🎯"        // obiettivo/goal
)

/** Contenuto del picker emoji senza Popup wrapper — usato come overlay inline nei Dialog. */
@Composable
fun EmojiPickerContent(
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = DialogShape,
        shadowElevation = 8.dp,
        color = Color.Transparent,
        border = BorderStroke(1.dp, tonalBorderColor()),
        modifier = modifier
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(6),
            modifier = Modifier.background(appBackgroundBrush()).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(COMMON_EMOJIS) { emoji ->
                Text(
                    text = emoji,
                    fontSize = 24.sp,
                    modifier = Modifier
                        .clickable { onSelect(emoji) }
                        .padding(8.dp)
                )
            }
        }
    }
}

/** Wrapper Popup per il callsite delle task (DayViewScreen). */
@Composable
fun EmojiPicker(
    onEmojiSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Popup(
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        EmojiPickerContent(
            onSelect = { onEmojiSelected(it); onDismiss() }
        )
    }
}
