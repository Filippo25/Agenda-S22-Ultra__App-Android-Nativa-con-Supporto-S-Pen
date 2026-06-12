package com.agenda.data.backup

import com.agenda.data.model.DrawingStrokeEntity
import com.agenda.data.model.EventEntity
import com.agenda.data.model.EventOverrideEntity
import com.agenda.data.model.GlobalNoteEntity
import com.agenda.data.model.NotepadStrokeEntity
import com.agenda.data.model.TaskEntity
import kotlinx.serialization.Serializable

@Serializable
data class AppBackup(
    val formatVersion: Int = 1,
    val schemaVersion: Int,
    val appVersionCode: Int,
    val appVersionName: String,
    val exportedAtMillis: Long,
    val exportedAtIso: String,
    val tasks: List<TaskDto>,
    val drawingStrokes: List<DrawingStrokeDto>,
    val globalNotes: List<GlobalNoteDto>,
    val notepadStrokes: List<NotepadStrokeDto>,
    val settings: SettingsSnapshot,
    val recurrenceOverrides: List<RecurrenceOverrideDto> = emptyList(),
    val events: List<EventDto> = emptyList(),
    val eventOverrides: List<EventOverrideDto> = emptyList()
)

@Serializable
data class SettingsSnapshot(
    val themeMode: Int,
    val separatorInterval: Int,
    val extraRows: Int
)

@Serializable
data class TaskDto(
    val id: Long,
    val dayDate: String,
    val orderIndex: Int,
    val text: String,
    val textSize: Int,
    val textColor: Int,
    val emoji: String?,
    val isCompleted: Boolean,
    val parentTaskId: Long?,
    val reminderTime: String?,
    val reminderOffset: Int?,
    val reminderOffsets: String?,
    val createdAt: Long,
    val recurrenceType: String? = null,
    val recurrenceInterval: Int = 1,
    val recurrenceWeekdays: String? = null,
    val recurrenceWeekOfMonth: Int? = null,
    val recurrenceEndType: String? = null,
    val recurrenceEndDate: String? = null,
    val recurrenceEndCount: Int? = null,
    val recurrenceExceptions: String? = null
)

@Serializable
data class RecurrenceOverrideDto(
    val templateId: Long,
    val occurrenceDate: String,
    val isCompleted: Boolean
)

@Serializable
data class DrawingStrokeDto(
    val id: Long,
    val dayDate: String,
    val pathData: String,
    val color: Int,
    val strokeWidth: Float,
    val orderIndex: Int
)

@Serializable
data class GlobalNoteDto(
    val id: Long,
    val orderIndex: Int,
    val text: String,
    val textSize: Int,
    val textColor: Int,
    val emoji: String?,
    val isCompleted: Boolean,
    val parentNoteId: Long?,
    val createdAt: Long
)

@Serializable
data class NotepadStrokeDto(
    val id: Long,
    val pathData: String,
    val color: Int,
    val strokeWidth: Float,
    val orderIndex: Int
)

fun TaskEntity.toDto() = TaskDto(
    id = id, dayDate = dayDate, orderIndex = orderIndex, text = text,
    textSize = textSize, textColor = textColor, emoji = emoji,
    isCompleted = isCompleted, parentTaskId = parentTaskId,
    reminderTime = reminderTime, reminderOffset = reminderOffset,
    reminderOffsets = reminderOffsets, createdAt = createdAt,
    recurrenceType = recurrenceType, recurrenceInterval = recurrenceInterval,
    recurrenceWeekdays = recurrenceWeekdays, recurrenceWeekOfMonth = recurrenceWeekOfMonth,
    recurrenceEndType = recurrenceEndType, recurrenceEndDate = recurrenceEndDate,
    recurrenceEndCount = recurrenceEndCount, recurrenceExceptions = recurrenceExceptions
)

fun TaskDto.toEntity() = TaskEntity(
    id = id, dayDate = dayDate, orderIndex = orderIndex, text = text,
    textSize = textSize, textColor = textColor, emoji = emoji,
    isCompleted = isCompleted, parentTaskId = parentTaskId,
    reminderTime = reminderTime, reminderOffset = reminderOffset,
    reminderOffsets = reminderOffsets, createdAt = createdAt,
    recurrenceType = recurrenceType, recurrenceInterval = recurrenceInterval,
    recurrenceWeekdays = recurrenceWeekdays, recurrenceWeekOfMonth = recurrenceWeekOfMonth,
    recurrenceEndType = recurrenceEndType, recurrenceEndDate = recurrenceEndDate,
    recurrenceEndCount = recurrenceEndCount, recurrenceExceptions = recurrenceExceptions
)

fun DrawingStrokeEntity.toDto() = DrawingStrokeDto(
    id = id, dayDate = dayDate, pathData = pathData,
    color = color, strokeWidth = strokeWidth, orderIndex = orderIndex
)

fun DrawingStrokeDto.toEntity() = DrawingStrokeEntity(
    id = id, dayDate = dayDate, pathData = pathData,
    color = color, strokeWidth = strokeWidth, orderIndex = orderIndex
)

fun GlobalNoteEntity.toDto() = GlobalNoteDto(
    id = id, orderIndex = orderIndex, text = text,
    textSize = textSize, textColor = textColor, emoji = emoji,
    isCompleted = isCompleted, parentNoteId = parentNoteId, createdAt = createdAt
)

fun GlobalNoteDto.toEntity() = GlobalNoteEntity(
    id = id, orderIndex = orderIndex, text = text,
    textSize = textSize, textColor = textColor, emoji = emoji,
    isCompleted = isCompleted, parentNoteId = parentNoteId, createdAt = createdAt
)

fun NotepadStrokeEntity.toDto() = NotepadStrokeDto(
    id = id, pathData = pathData, color = color,
    strokeWidth = strokeWidth, orderIndex = orderIndex
)

fun NotepadStrokeDto.toEntity() = NotepadStrokeEntity(
    id = id, pathData = pathData, color = color,
    strokeWidth = strokeWidth, orderIndex = orderIndex
)

fun RecurrenceOverrideDto.toEntity() = com.agenda.data.model.RecurrenceOverrideEntity(
    templateId = templateId, occurrenceDate = occurrenceDate, isCompleted = isCompleted
)

fun com.agenda.data.model.RecurrenceOverrideEntity.toDto() = RecurrenceOverrideDto(
    templateId = templateId, occurrenceDate = occurrenceDate, isCompleted = isCompleted
)

@Serializable
data class EventDto(
    val id: Long,
    val name: String,
    val dayDate: String,
    val time: String?,
    val color: Int,
    val emoji: String?,
    val notificationOffsets: String?,
    val category: String,
    val birthYear: Int?,
    val recurrenceType: String?,
    val recurrenceInterval: Int,
    val recurrenceWeekdays: String?,
    val recurrenceWeekOfMonth: Int?,
    val recurrenceEndType: String?,
    val recurrenceEndDate: String?,
    val recurrenceEndCount: Int?,
    val recurrenceExceptions: String?,
    val createdAt: Long
)

@Serializable
data class EventOverrideDto(
    val eventId: Long,
    val occurrenceDate: String,
    val isSkipped: Boolean
)

fun EventEntity.toDto() = EventDto(
    id = id, name = name, dayDate = dayDate, time = time, color = color,
    emoji = emoji, notificationOffsets = notificationOffsets, category = category,
    birthYear = birthYear, recurrenceType = recurrenceType,
    recurrenceInterval = recurrenceInterval, recurrenceWeekdays = recurrenceWeekdays,
    recurrenceWeekOfMonth = recurrenceWeekOfMonth, recurrenceEndType = recurrenceEndType,
    recurrenceEndDate = recurrenceEndDate, recurrenceEndCount = recurrenceEndCount,
    recurrenceExceptions = recurrenceExceptions, createdAt = createdAt
)

fun EventDto.toEntity() = EventEntity(
    id = id, name = name, dayDate = dayDate, time = time, color = color,
    emoji = emoji, notificationOffsets = notificationOffsets, category = category,
    birthYear = birthYear, recurrenceType = recurrenceType,
    recurrenceInterval = recurrenceInterval, recurrenceWeekdays = recurrenceWeekdays,
    recurrenceWeekOfMonth = recurrenceWeekOfMonth, recurrenceEndType = recurrenceEndType,
    recurrenceEndDate = recurrenceEndDate, recurrenceEndCount = recurrenceEndCount,
    recurrenceExceptions = recurrenceExceptions, createdAt = createdAt
)

fun EventOverrideEntity.toDto() = EventOverrideDto(
    eventId = eventId, occurrenceDate = occurrenceDate, isSkipped = isSkipped
)

fun EventOverrideDto.toEntity() = EventOverrideEntity(
    eventId = eventId, occurrenceDate = occurrenceDate, isSkipped = isSkipped
)
