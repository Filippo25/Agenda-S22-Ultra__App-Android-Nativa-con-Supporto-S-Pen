package com.agenda.data.repository

import com.agenda.data.db.NotepadStrokeDao
import com.agenda.data.model.NotepadStrokeEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotepadStrokeRepositoryImpl @Inject constructor(
    private val notepadStrokeDao: NotepadStrokeDao
) : NotepadStrokeRepository {

    override fun observeAll(): Flow<List<NotepadStrokeEntity>> =
        notepadStrokeDao.observeAll()

    override suspend fun getAllOnce(): List<NotepadStrokeEntity> =
        notepadStrokeDao.getAllOnce()

    override suspend fun insertStroke(stroke: NotepadStrokeEntity): Long =
        notepadStrokeDao.insertStroke(stroke)

    override suspend fun deleteStroke(stroke: NotepadStrokeEntity) =
        notepadStrokeDao.deleteStroke(stroke)

    override suspend fun deleteStrokeById(strokeId: Long) =
        notepadStrokeDao.deleteStrokeById(strokeId)

    override suspend fun getNextOrderIndex(): Int =
        (notepadStrokeDao.getMaxIndex() ?: -1) + 1

    override suspend fun getLastStroke(): NotepadStrokeEntity? =
        notepadStrokeDao.getLastStroke()
}
