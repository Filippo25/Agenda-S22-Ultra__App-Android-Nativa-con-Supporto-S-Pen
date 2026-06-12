package com.agenda.ui.drawing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Separatore verticale sottile tra i gruppi di strumenti della PenToolbar.
// Distinto da ui/components/ToolbarDivider: metriche diverse (h22, nessun padding).
@Composable
internal fun PenToolbarDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    )
}
