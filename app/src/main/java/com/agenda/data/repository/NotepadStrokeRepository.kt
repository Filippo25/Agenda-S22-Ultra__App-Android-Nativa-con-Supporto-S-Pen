package com.agenda.data.repository

import com.agenda.data.model.NotepadStrokeEntity
import kotlinx.coroutines.flow.Flow

interface NotepadStrokeRepository {
    fun observeAll(): Flow<List<NotepadStrokeEntity>>
    suspend fun getAllOnce(): List<NotepadStrokeEntity>
    suspend fun insertStroke(stroke: NotepadStrokeEntity): Long
    suspend fun deleteStroke(stroke: NotepadStrokeEntity)
    suspend fun deleteStrokeById(strokeId: Long)
    suspend fun getNextOrderIndex(): Int
    suspend fun getLastStroke(): NotepadStrokeEntity?
}
