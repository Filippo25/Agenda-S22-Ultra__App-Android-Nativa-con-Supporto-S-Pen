package com.agenda.data.repository

import com.agenda.data.model.DrawingStrokeEntity
import kotlinx.coroutines.flow.Flow

interface DrawingRepository {
    fun getStrokesForDay(date: String): Flow<List<DrawingStrokeEntity>>
    suspend fun insertStroke(stroke: DrawingStrokeEntity): Long
    suspend fun deleteStroke(stroke: DrawingStrokeEntity)
    suspend fun deleteStrokeById(strokeId: Long)
    suspend fun getStrokesForDayOnce(date: String): List<DrawingStrokeEntity>
    suspend fun getNextOrderIndex(date: String): Int
    suspend fun getLastStrokeForDay(date: String): DrawingStrokeEntity?
}
