package com.agenda.data.repository

import com.agenda.data.model.GlobalNoteEntity
import kotlinx.coroutines.flow.Flow

interface GlobalNoteRepository {
    fun observeAll(): Flow<List<GlobalNoteEntity>>
    suspend fun upsert(note: GlobalNoteEntity): Long
    suspend fun update(note: GlobalNoteEntity)
    suspend fun delete(note: GlobalNoteEntity)
    suspend fun complete(noteId: Long)
    suspend fun uncomplete(noteId: Long)
    suspend fun getNextOrderIndex(): Int
    suspend fun getByRow(rowIndex: Int): GlobalNoteEntity?
    suspend fun updateOrderIndex(noteId: Long, newIndex: Int)
}
