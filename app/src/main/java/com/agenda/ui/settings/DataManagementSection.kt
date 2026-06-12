package com.agenda.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun DataManagementSection(
    viewModel: DataManagementViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportToUri(it) } }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importFromUri(it) } }

    SectionHeader(icon = Icons.Filled.Storage, label = "Gestione dati")
    Spacer(modifier = Modifier.height(12.dp))

    DataRow(
        icon = Icons.Filled.FileUpload,
        label = "Esporta backup",
        description = "Salva tutti i dati e le impostazioni in un file JSON",
        tint = MaterialTheme.colorScheme.onSurface,
        enabled = state !is DataMgmtState.Exporting,
        onClick = {
            val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm"))
            exportLauncher.launch("agenda-backup-$ts.json")
        }
    )

    DataRow(
        icon = Icons.Filled.FileDownload,
        label = "Importa backup",
        description = "Sovrascrive tutti i dati attuali con quelli del file",
        tint = MaterialTheme.colorScheme.onSurface,
        enabled = state !is DataMgmtState.Importing,
        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
    )

    DataRow(
        icon = Icons.Filled.DeleteForever,
        label = "Elimina tutto",
        description = "Cancella definitivamente tutti i dati dell'app",
        tint = MaterialTheme.colorScheme.error,
        enabled = state !is DataMgmtState.Resetting,
        onClick = { showResetDialog = true }
    )

    if (showResetDialog) {
        ResetConfirmDialog(
            onConfirm = {
                showResetDialog = false
                viewModel.wipeAll()
            },
            onDismiss = { showResetDialog = false }
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    when (val s = state) {
        is DataMgmtState.Exporting -> ProgressLine("Esportazione in corso...")
        is DataMgmtState.Importing -> ProgressLine("Importazione in corso...")
        is DataMgmtState.Resetting -> ProgressLine("Eliminazione in corso...")
        is DataMgmtState.Success -> {
            Text(
                text = s.message,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp)
            )
            LaunchedEffect(s) {
                delay(3000)
                viewModel.consumeState()
            }
        }
        is DataMgmtState.Error -> {
            Text(
                text = s.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp)
            )
            LaunchedEffect(s) {
                delay(5000)
                viewModel.consumeState()
            }
        }
        DataMgmtState.Idle -> {}
    }
}

@Composable
private fun DataRow(
    icon: ImageVector,
    label: String,
    description: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val contentAlpha = if (enabled) 1f else 0.4f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint.copy(alpha = contentAlpha)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = tint.copy(alpha = contentAlpha)
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
            )
        }
    }
}

@Composable
private fun ProgressLine(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
    ) {
        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
