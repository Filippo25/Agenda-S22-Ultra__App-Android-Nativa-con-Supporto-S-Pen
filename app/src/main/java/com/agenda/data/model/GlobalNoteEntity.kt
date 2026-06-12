package com.agenda.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "global_notes")
data class GlobalNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val orderIndex: Int,
    val text: String,
    val textSize: Int = 2,
    val textColor: Int = 0,    // 0=Neutro, 1=Verde, 2=Arancione, 3=Rosso
    val emoji: String? = null,
    val isCompleted: Boolean = false,
    val parentNoteId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
