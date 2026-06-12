package com.agenda.ui.reminder

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.agenda.ui.theme.DialogShape
import com.agenda.ui.theme.appBackgroundBrush
import com.agenda.ui.theme.tonalBorderColor

@Composable
fun ReminderPopup(
    initialHours: String = "",
    initialMinutes: String = "",
    initialOffsets: List<Int> = emptyList(),
    onConfirm: (hours: String?, minutes: String?, offsets: List<Int>) -> Unit,
    onDismiss: () -> Unit,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {}
) {
    var hoursValue by remember {
        val s = initialHours.filter { it.isDigit() }.take(2)
        mutableStateOf(TextFieldValue(s, TextRange(s.length)))
    }
    var minutesValue by remember {
        val s = initialMinutes.filter { it.isDigit() }.take(2)
        mutableStateOf(TextFieldValue(s, TextRange(s.length)))
    }
    var selectedPresets by remember {
        mutableStateOf(initialOffsets.filter { it in PRESET_OFFSETS }.toSet())
    }
    val initialCustom = initialOffsets.firstOrNull { it !in PRESET_OFFSETS && it > 0 }
    var customEnabled by remember { mutableStateOf(initialCustom != null) }
    var customText by remember { mutableStateOf(initialCustom?.toString().orEmpty()) }
    var showExactAlarmRationale by remember { mutableStateOf(false) }

    val hoursFocus = remember { FocusRequester() }
    val minutesFocus = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current

    val hoursValid = hoursValue.text.toIntOrNull()?.let { it in 0..23 } == true
    val minutesValid = minutesValue.text.toIntOrNull()?.let { it in 0..59 } == true
    // Calcola i minuti con auto-completamento (vuoto→"00", cifra singola→aggiunge "0" a destra)
    val effectiveMinutes = when {
        minutesValue.text.isEmpty() -> "00"
        minutesValue.text.length == 1 -> minutesValue.text + "0"
        else -> minutesValue.text
    }
    val effectiveMinutesValid = effectiveMinutes.toIntOrNull()?.let { it in 0..59 } == true
    val customValid = !customEnabled || (customText.toIntOrNull()?.let { it in 1..1440 } == true)
    val bothEmpty = hoursValue.text.isEmpty() && minutesValue.text.isEmpty()
    val canSave = bothEmpty || (hoursValid && effectiveMinutesValid && customValid)

    // Auto-completa i minuti e salva; usata sia dal tasto Done della tastiera sia dal bottone Salva.
    fun performSave() {
        // Entrambi i campi vuoti → segnala cancellazione promemoria
        if (bothEmpty) {
            keyboardController?.hide()
            onConfirm(null, null, emptyList())
            onDismiss()
            return
        }
        val completed = when {
            minutesValue.text.isEmpty() -> "00"
            minutesValue.text.length == 1 -> minutesValue.text + "0"
            else -> minutesValue.text
        }
        minutesValue = minutesValue.copy(text = completed, selection = TextRange(completed.length))
        keyboardController?.hide()

        val hv = hoursValue.text.toIntOrNull()?.let { it in 0..23 } == true
        val mv = completed.toIntOrNull()?.let { it in 0..59 } == true
        val cv = !customEnabled || (customText.toIntOrNull()?.let { it in 1..1440 } == true)
        if (!hv || !mv || !cv) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) {
            onRequestNotificationPermission()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!am.canScheduleExactAlarms()) {
                showExactAlarmRationale = true
                return
            }
        }
        val hh = "%02d".format(hoursValue.text.toInt())
        val mm = "%02d".format(completed.toInt())
        val custom = customText.toIntOrNull()?.takeIf { customEnabled && it in 1..1440 }
        val finalOffsets = (selectedPresets + listOfNotNull(custom)).distinct().sorted()
        onConfirm(hh, mm, finalOffsets)
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = DialogShape,
            color = Color.Transparent,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, tonalBorderColor())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(appBackgroundBrush())
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                // ── Header ───────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = "Promemoria",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "×",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                // ── Orario ───────────────────────────────────────────
                Text(
                    text = "ORARIO",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ClockDigitBox(
                        value = hoursValue,
                        onValueChange = { tv ->
                            val digits = tv.text.filter { it.isDigit() }.take(2)
                            hoursValue = tv.copy(
                                text = digits,
                                selection = TextRange(digits.length.coerceAtMost(tv.selection.end))
                            )
                            if (digits.length == 2) minutesFocus.requestFocus()
                        },
                        isError = hoursValue.text.isNotEmpty() && !hoursValid,
                        placeholder = "00",
                        focusRequester = hoursFocus,
                        imeAction = ImeAction.Next,
                        onImeAction = { minutesFocus.requestFocus() }
                    )
                    Text(
                        text = ":",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    ClockDigitBox(
                        value = minutesValue,
                        onValueChange = { tv ->
                            val digits = tv.text.filter { it.isDigit() }.take(2)
                            minutesValue = tv.copy(
                                text = digits,
                                selection = TextRange(digits.length.coerceAtMost(tv.selection.end))
                            )
                        },
                        isError = minutesValue.text.isNotEmpty() && !minutesValid,
                        placeholder = "00",
                        focusRequester = minutesFocus,
                        imeAction = ImeAction.Done,
                        onImeAction = { performSave() },
                        onBackspaceWhenEmpty = {
                            // Retromarcia: riporta il focus sulle ore con cursore in fondo
                            hoursValue = hoursValue.copy(selection = TextRange(hoursValue.text.length))
                            hoursFocus.requestFocus()
                            true
                        }
                    )
                }

                LaunchedEffect(Unit) {
                    hoursFocus.requestFocus()
                    keyboardController?.show()
                }

                if ((hoursValue.text.isNotEmpty() && !hoursValid) ||
                    (minutesValue.text.isNotEmpty() && !minutesValid)
                ) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Orario non valido — inserisci 00:00 – 23:59",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(24.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                Spacer(Modifier.height(20.dp))

                // ── Anticipo notifica ────────────────────────────────
                Text(
                    text = "AVVISAMI PRIMA",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))

                val rows = PRESET_OFFSETS.chunked(3)
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { minutes ->
                            val selected = minutes in selectedPresets
                            OffsetToggleButton(
                                label = formatOffsetLabel(minutes),
                                selected = selected,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    selectedPresets = if (selected)
                                        selectedPresets - minutes
                                    else
                                        selectedPresets + minutes
                                }
                            )
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }

                // Toggle personalizzato
                OffsetToggleButton(
                    label = if (customEnabled) "✓ Personalizzato" else "+ Personalizzato",
                    selected = customEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { customEnabled = !customEnabled }
                )

                if (customEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (!customValid)
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (!customValid) 1.5.dp else 1.dp,
                                    color = if (!customValid) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = customText,
                                onValueChange = { customText = it.filter { c -> c.isDigit() }.take(4) },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                decorationBox = { inner ->
                                    if (customText.isEmpty()) {
                                        Text(
                                            "0",
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "min prima",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Banner SCHEDULE_EXACT_ALARM — visibile solo se il permesso manca al momento del salvataggio
                if (showExactAlarmRationale) {
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "Per ricevere notifiche puntuali, attiva 'Sveglie e promemoria' nelle impostazioni di sistema.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    showExactAlarmRationale = false
                                    onOpenExactAlarmSettings()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Apri impostazioni", fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))

                // ── Footer ───────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Annulla", fontWeight = FontWeight.Medium)
                    }
                    Button(
                        onClick = { performSave() },
                        enabled = canSave,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("Salva", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ── Componenti interni ────────────────────────────────────────────────────────

/** Box stile orologio digitale per l'input HH o MM. */
@Composable
private fun ClockDigitBox(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    isError: Boolean,
    placeholder: String,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: () -> Unit = {},
    onBackspaceWhenEmpty: () -> Boolean = { false }
) {
    Box(
        modifier = Modifier
            .size(width = 86.dp, height = 76.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isError)
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                else
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            )
            .border(
                width = if (isError) 1.5.dp else 1.dp,
                color = if (isError)
                    MaterialTheme.colorScheme.error
                else
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                shape = RoundedCornerShape(18.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = if (isError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(onAny = { onImeAction() }),
            modifier = (focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown
                        && event.key == Key.Backspace
                        && value.text.isEmpty()
                    ) {
                        onBackspaceWhenEmpty()
                    } else false
                },
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            textAlign = TextAlign.Center
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

/** Chip selezionabile per gli offset di anticipo. */
@Composable
private fun OffsetToggleButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected)
        MaterialTheme.colorScheme.primary
    else
        MaterialTheme.colorScheme.surfaceVariant

    val fg = if (selected)
        MaterialTheme.colorScheme.onPrimary
    else
        MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
            textAlign = TextAlign.Center
        )
    }
}

// ── Costanti & utility ────────────────────────────────────────────────────────

private val PRESET_OFFSETS = listOf(5, 10, 15, 30, 60, 120)

private fun formatOffsetLabel(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes == 60 -> "1 ora"
    minutes % 60 == 0 -> "${minutes / 60} ore"
    else -> {
        val h = minutes / 60
        val m = minutes % 60
        "${h}h ${m}m"
    }
}
