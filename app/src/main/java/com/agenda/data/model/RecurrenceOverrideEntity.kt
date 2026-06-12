package com.agenda.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "recurrence_overrides",
    primaryKeys = ["templateId", "occurrenceDate"],
    indices = [Index(value = ["templateId"])],
    foreignKeys = [ForeignKey(
        entity = TaskEntity::class,
        parentColumns = ["id"],
        childColumns = ["templateId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class RecurrenceOverrideEntity(
    val templateId: Long,
    val occurrenceDate: String,   // yyyy-MM-dd
    @ColumnInfo(defaultValue = "0")
    val isCompleted: Boolean = false
)
