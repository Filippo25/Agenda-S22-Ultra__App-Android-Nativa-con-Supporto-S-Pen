package com.agenda.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "events",
    indices = [Index(value = ["dayDate"]), Index(value = ["recurrenceType"])]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dayDate: String,                           // yyyy-MM-dd, anchor
    val time: String? = null,                      // HH:mm, null = tutto il giorno
    @ColumnInfo(defaultValue = "0")
    val color: Int = 0,                            // 0=rosso, 1=blu, 2=verde, 3=giallo
    val emoji: String? = null,
    val notificationOffsets: String? = null,       // CSV minuti-prima
    @ColumnInfo(defaultValue = "'NORMAL'")
    val category: String = "NORMAL",               // NORMAL | BIRTHDAY
    val birthYear: Int? = null,                    // solo BIRTHDAY, opzionale
    val recurrenceType: String? = null,            // DAILY|WEEKLY|MONTHLY_BY_DAY|MONTHLY_BY_WEEKDAY|YEARLY
    @ColumnInfo(defaultValue = "1")
    val recurrenceInterval: Int = 1,
    val recurrenceWeekdays: String? = null,        // CSV ISO 1..7
    val recurrenceWeekOfMonth: Int? = null,        // 1..4 oppure -1 (ultimo)
    val recurrenceEndType: String? = null,         // NEVER|ON_DATE|AFTER_COUNT
    val recurrenceEndDate: String? = null,         // yyyy-MM-dd
    val recurrenceEndCount: Int? = null,           // N occorrenze totali incluso anchor
    val recurrenceExceptions: String? = null,      // CSV yyyy-MM-dd
    val createdAt: Long = System.currentTimeMillis()
)
