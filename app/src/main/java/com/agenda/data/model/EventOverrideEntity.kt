package com.agenda.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "event_overrides",
    primaryKeys = ["eventId", "occurrenceDate"],
    indices = [Index(value = ["eventId"])],
    foreignKeys = [ForeignKey(
        entity = EventEntity::class,
        parentColumns = ["id"],
        childColumns = ["eventId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class EventOverrideEntity(
    val eventId: Long,
    val occurrenceDate: String,    // yyyy-MM-dd
    @ColumnInfo(defaultValue = "0")
    val isSkipped: Boolean = false
)
