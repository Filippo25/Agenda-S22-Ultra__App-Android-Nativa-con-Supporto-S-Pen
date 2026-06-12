package com.agenda.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "drawing_strokes",
    indices = [Index(value = ["dayDate"])]
)
data class DrawingStrokeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dayDate: String,        // formato "yyyy-MM-dd", legato al giorno
    val pathData: String,       // JSON array di StrokePoint
    val color: Int,             // colore ARGB
    val strokeWidth: Float,     // spessore tratto
    val orderIndex: Int         // per undo/redo
)
