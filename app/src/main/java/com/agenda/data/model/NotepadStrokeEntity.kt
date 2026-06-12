package com.agenda.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notepad_strokes")
data class NotepadStrokeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val pathData: String,
    val color: Int,
    val strokeWidth: Float,
    val orderIndex: Int
)
