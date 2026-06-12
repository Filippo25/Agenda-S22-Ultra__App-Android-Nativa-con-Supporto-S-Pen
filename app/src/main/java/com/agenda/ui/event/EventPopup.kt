package com.agenda.ui.event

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.agenda.data.model.EventEntity
import com.agenda.data.recurrence.EventOccurrence
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import com.agenda.ui.components.EmojiPickerContent
import com.agenda.ui.theme.DialogShape
import com.agenda.ui.theme.appBackgroundBrush
import com.agenda.ui.theme.tonalBorderColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

// Presets ricorrenza
private val RECURRENCE_PRESETS = listOf(
    "Non si ripete" to (null as String?),
    "Ogni giorno" to "DAILY",
    "Ogni settimana" to "WEEKLY",
    "Ogni mese" to "MONTHLY_BY_DAY",
    "Ogni anno" to "YEARLY",
    "Personalizza" to "WEEKLY_CUSTOM"
)

private val EVENT_COLORS = listOf(
    0 to Color(0xFF455A64),  // Neutro — Blue Grey 700
    1 to Color(0xFF2E7D32),  // Verde — Green 800
    2 to Color(0xFFE65100),  // Arancione — Deep Orange 900
    3 to Color(0xFFC62828)   // Rosso — Red 900
)

private val MONTHS_IT = listOf(
    "Gennaio","Febbraio","Marzo","Aprile","Maggio","Giugno",
    "Luglio","Agosto","Settembre","Ottobre","Novembre","Dicembre"
)

@Composable
fun EventPopup(
    initialDate: LocalDate,
    existingOccurrence: EventOccurrence? = null,
    onConfirm: (EventEntity) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isEdit = existingOccurrence?.event != null
    val existing = existingOccurrence?.event

    // Modalità compleanno
    var birthdayMode by remember { mutableStateOf(existing?.category == "BIRTHDAY") }

    // Campi comuni
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var selectedColor by remember { mutableIntStateOf(existing?.color ?: 0) }
    var selectedEmoji by remember { mutableStateOf(existing?.emoji) }
    var showEmojiPicker by remember { mutableStateOf(false) }

    // Campi evento normale
    val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
    var eventDate by remember {
        mutableStateOf(
            if (existing?.dayDate != null) LocalDate.parse(existing.dayDate, dateFmt)
            else initialDate
        )
    }
    var hoursValue by remember {
        val s = (existing?.time?.substringBefore(":") ?: "").filter { it.isDigit() }.take(2)
        mutableStateOf(TextFieldValue(s, TextRange(s.length)))
    }
    var minutesValue by remember {
        val s = if (existing?.time?.contains(":") == true) {
            existing.time.substringAfter(":").filter { it.isDigit() }.take(2)
        } else ""
        mutableStateOf(TextFieldValue(s, TextRange(s.length)))
    }
    var selectedRecurrence by remember {
        mutableStateOf(
            RECURRENCE_PRESETS.firstOrNull { it.second == existing?.recurrenceType }?.first
                ?: "Non si ripete"
        )
    }
    var customWeekdays by remember {
        mutableStateOf(
            existing?.recurrenceWeekdays
                ?.split(",")?.mapNotNull { it.toIntOrNull() }?.toSet()
                ?: emptySet()
        )
    }
    var showWeekdayPicker by remember { mutableStateOf(false) }

    // Campi compleanno
    var birthDay by remember {
        mutableStateOf(
            existing?.let { LocalDate.parse(it.dayDate, dateFmt).dayOfMonth.toString() }
                ?: initialDate.dayOfMonth.toString()
        )
    }
    var birthMonth by remember {
        mutableIntStateOf(
            existing?.let { LocalDate.parse(it.dayDate, dateFmt).monthValue - 1 }
                ?: (initialDate.monthValue - 1)
        )
    }
    var birthYearText by remember { mutableStateOf(existing?.birthYear?.toString() ?: "") }

    val nameFocus = remember { FocusRequester() }

    val hoursValid = hoursValue.text.toIntOrNull()?.let { it in 0..23 } ?: hoursValue.text.isEmpty()
    val minutesValid = minutesValue.text.toIntOrNull()?.let { it in 0..59 } ?: minutesValue.text.isEmpty()

    fun buildEntity(): EventEntity? {
        if (name.isBlank()) return null
        val timeStr = if (hoursValue.text.isNotEmpty() && minutesValue.text.isNotEmpty()) {
            "%02d:%02d".format(hoursValue.text.toIntOrNull() ?: 0, minutesValue.text.toIntOrNull() ?: 0)
        } else null

        return if (birthdayMode) {
            val day = birthDay.toIntOrNull() ?: return null
            val month = birthMonth + 1
            val year = birthYearText.toIntOrNull()
            val dayDate = try { LocalDate.of(year ?: 2000, month, day).format(dateFmt) } catch (_: Exception) { return null }
            EventEntity(
                id = existing?.id ?: 0L,
                name = name.trim(),
                dayDate = dayDate,
                time = null,
                color = 3,
                emoji = "🎂",
                category = "BIRTHDAY",
                birthYear = year,
                recurrenceType = "YEARLY",
                recurrenceInterval = 1,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
        } else {
            val recType = RECURRENCE_PRESETS.firstOrNull { it.first == selectedRecurrence }?.second
            val (actualRecType, weekdays) = when (recType) {
                "WEEKLY_CUSTOM" -> "WEEKLY" to customWeekdays.sorted().joinToString(",").ifEmpty { null }
                else -> recType to null
            }
            EventEntity(
                id = existing?.id ?: 0L,
                name = name.trim(),
                dayDate = eventDate.format(dateFmt),
                time = timeStr,
                color = selectedColor,
                emoji = selectedEmoji,
                category = "NORMAL",
                recurrenceType = actualRecType,
                recurrenceWeekdays = weekdays,
                recurrenceInterval = 1,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
        }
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
            Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(appBackgroundBrush())
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ── Header ───────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEdit) "Modifica evento" else "Nuovo evento",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    // Toggle compleanno
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (birthdayMode) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { birthdayMode = !birthdayMode },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🎂", fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("×", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(Modifier.height(20.dp))

                // ── Nome ────────────────────────────────────────────────
                SectionLabel("NOME")
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = {}),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(nameFocus),
                        decorationBox = { inner ->
                            if (name.isEmpty()) {
                                Text(
                                    text = if (birthdayMode) "Nome persona" else "Nome evento",
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                )
                            }
                            inner()
                        }
                    )
                }

                if (birthdayMode) {
                    BirthdayFields(
                        birthDay = birthDay,
                        onBirthDayChange = { birthDay = it },
                        birthMonth = birthMonth,
                        onBirthMonthChange = { birthMonth = it },
                        birthYearText = birthYearText,
                        onBirthYearChange = { birthYearText = it },
                        name = name
                    )
                } else {
                    NormalEventFields(
                        eventDate = eventDate,
                        hoursValue = hoursValue,
                        minutesValue = minutesValue,
                        hoursValid = hoursValid,
                        minutesValid = minutesValid,
                        onHoursChange = { hoursValue = it },
                        onMinutesChange = { minutesValue = it },
                        selectedRecurrence = selectedRecurrence,
                        onRecurrenceChange = { selectedRecurrence = it },
                        onOpenWeekdayPicker = { showWeekdayPicker = true },
                        selectedColor = selectedColor,
                        onColorChange = { selectedColor = it },
                        selectedEmoji = selectedEmoji,
                        onEmojiClick = { showEmojiPicker = true }
                    )
                }

                Spacer(Modifier.height(24.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(20.dp))

                // ── Footer ───────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = { onDelete(); onDismiss() },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                        ) {
                            Text("Elimina", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Annulla", fontWeight = FontWeight.Medium)
                        }
                    }
                    Button(
                        onClick = {
                            buildEntity()?.let { onConfirm(it); onDismiss() }
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.weight(1f).height(50.dp),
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
            // Overlay emoji picker nella stessa Surface per evitare problemi z-index tra finestre Android
            if (showEmojiPicker) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { showEmojiPicker = false },
                    contentAlignment = Alignment.Center
                ) {
                    EmojiPickerContent(
                        onSelect = { selectedEmoji = it; showEmojiPicker = false },
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
            }
        }
    }

    if (showWeekdayPicker) {
        WeekdayPickerDialog(
            initialSelection = customWeekdays,
            onConfirm = { customWeekdays = it },
            onDismiss = { showWeekdayPicker = false }
        )
    }

    LaunchedEffect(Unit) { nameFocus.requestFocus() }
}

@Composable
private fun NormalEventFields(
    eventDate: LocalDate,
    hoursValue: TextFieldValue,
    minutesValue: TextFieldValue,
    hoursValid: Boolean,
    minutesValid: Boolean,
    onHoursChange: (TextFieldValue) -> Unit,
    onMinutesChange: (TextFieldValue) -> Unit,
    selectedRecurrence: String,
    onRecurrenceChange: (String) -> Unit,
    onOpenWeekdayPicker: () -> Unit,
    selectedColor: Int,
    onColorChange: (Int) -> Unit,
    selectedEmoji: String?,
    onEmojiClick: () -> Unit
) {
    val hoursFocus = remember { FocusRequester() }
    val minutesFocus = remember { FocusRequester() }

    Spacer(Modifier.height(18.dp))
    SectionLabel("ORARIO")
    Spacer(Modifier.height(10.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        TimeDigitBox(
            value = hoursValue,
            onValueChange = { tv ->
                val digits = tv.text.filter { it.isDigit() }.take(2)
                onHoursChange(tv.copy(text = digits, selection = TextRange(digits.length)))
                if (digits.length == 2) minutesFocus.requestFocus()
            },
            isError = !hoursValid,
            placeholder = "HH",
            focusRequester = hoursFocus,
            imeAction = ImeAction.Next,
            onImeAction = { minutesFocus.requestFocus() },
            modifier = Modifier.width(72.dp)
        )
        Text(
            text = ":",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        TimeDigitBox(
            value = minutesValue,
            onValueChange = { tv ->
                val digits = tv.text.filter { it.isDigit() }.take(2)
                onMinutesChange(tv.copy(text = digits, selection = TextRange(digits.length)))
            },
            isError = !minutesValid,
            placeholder = "MM",
            focusRequester = minutesFocus,
            imeAction = ImeAction.Done,
            onBackspaceWhenEmpty = {
                onHoursChange(hoursValue.copy(selection = TextRange(hoursValue.text.length)))
                hoursFocus.requestFocus()
                true
            },
            modifier = Modifier.width(72.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = if (hoursValue.text.isEmpty() && minutesValue.text.isEmpty()) "Tutto il giorno" else "",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(18.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Spacer(Modifier.height(18.dp))

    // Colore + Emoji
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionLabel("COLORE", modifier = Modifier.weight(2f))
        SectionLabel("EMOJI", modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(2f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EVENT_COLORS.forEach { (idx, color) ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (selectedColor == idx) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            else Modifier
                        )
                        .clickable { onColorChange(idx) }
                )
            }
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onEmojiClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(selectedEmoji ?: "😀", fontSize = 22.sp)
            }
            if (selectedEmoji != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "×",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }
    }

    Spacer(Modifier.height(18.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Spacer(Modifier.height(18.dp))

    SectionLabel("RICORRENZA")
    Spacer(Modifier.height(10.dp))
    RECURRENCE_PRESETS.chunked(2).forEach { pair ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            pair.forEach { (label, _) ->
                RecurrenceChip(
                    label = label,
                    selected = selectedRecurrence == label,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onRecurrenceChange(label)
                        if (label == "Personalizza") onOpenWeekdayPicker()
                    }
                )
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun BirthdayFields(
    birthDay: String,
    onBirthDayChange: (String) -> Unit,
    birthMonth: Int,
    onBirthMonthChange: (Int) -> Unit,
    birthYearText: String,
    onBirthYearChange: (String) -> Unit,
    name: String
) {
    Spacer(Modifier.height(18.dp))
    SectionLabel("DATA DI NASCITA")
    Spacer(Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Giorno
        Box(
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = birthDay,
                onValueChange = { onBirthDayChange(it.filter { c -> c.isDigit() }.take(2)) },
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (birthDay.isEmpty()) Text("GG", fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    inner()
                }
            )
        }

        // Mese
        Box(
            modifier = Modifier
                .weight(2f)
                .height(50.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("◀", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onBirthMonthChange((birthMonth - 1 + 12) % 12) }.padding(8.dp))
                Text(MONTHS_IT[birthMonth], fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface)
                Text("▶", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onBirthMonthChange((birthMonth + 1) % 12) }.padding(8.dp))
            }
        }

        // Anno
        Box(
            modifier = Modifier
                .weight(1.5f)
                .height(50.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = birthYearText,
                onValueChange = { onBirthYearChange(it.filter { c -> c.isDigit() }.take(4)) },
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (birthYearText.isEmpty()) Text("Anno", fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    inner()
                }
            )
        }
    }

    // Anteprima
    val today = LocalDate.now()
    val yearInt = birthYearText.toIntOrNull()
    val dayInt = birthDay.toIntOrNull()
    val previewText = if (name.isNotBlank() && dayInt != null) {
        val month = birthMonth + 1
        val ageStr = if (yearInt != null) {
            try {
                val bDate = LocalDate.of(yearInt, month, dayInt)
                val baseAge = today.year - yearInt
                val hasPassedThisYear = today >= LocalDate.of(today.year, month, dayInt)
                val age = if (hasPassedThisYear) baseAge else baseAge - 1
                " $age"
            } catch (_: Exception) { "" }
        } else ""
        "🎂 $name$ageStr"
    } else null

    if (previewText != null) {
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(previewText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun TimeDigitBox(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    isError: Boolean,
    placeholder: String,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: () -> Unit = {},
    onBackspaceWhenEmpty: () -> Boolean = { false },
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            )
            .border(
                1.dp,
                if (isError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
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
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.text.isEmpty()) Text(placeholder, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        textAlign = TextAlign.Center)
                    inner()
                }
            }
        )
    }
}

@Composable
private fun RecurrenceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth()
    )
}
