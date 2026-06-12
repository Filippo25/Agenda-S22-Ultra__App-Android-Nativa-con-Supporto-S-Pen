package com.agenda.data.repository

import com.agenda.data.db.GlobalNoteDao
import com.agenda.data.model.GlobalNoteEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GlobalNoteRepositoryImpl @Inject constructor(
    private val globalNoteDao: GlobalNoteDao
) : GlobalNoteRepository {

    override fun observeAll(): Flow<List<GlobalNoteEntity>> =
        globalNoteDao.observeAll()

    override suspend fun upsert(note: GlobalNoteEntity): Long =
        globalNoteDao.upsert(note)

    override suspend fun update(note: GlobalNoteEntity) =
        globalNoteDao.update(note)

    override suspend fun delete(note: GlobalNoteEntity) =
        globalNoteDao.delete(note)

    override suspend fun complete(noteId: Long) =
        globalNoteDao.complete(noteId)

    override suspend fun uncomplete(noteId: Long) =
        globalNoteDao.uncomplete(noteId)

    override suspend fun getNextOrderIndex(): Int =
        (globalNoteDao.getMaxOrderIndex() ?: -1) + 1

    override suspend fun getByRow(rowIndex: Int): GlobalNoteEntity? =
        globalNoteDao.getByRow(rowIndex)

    override suspend fun updateOrderIndex(noteId: Long, newIndex: Int) =
        globalNoteDao.updateOrderIndex(noteId, newIndex)
}
