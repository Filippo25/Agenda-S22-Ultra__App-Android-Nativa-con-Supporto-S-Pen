package com.agenda.data.repository

import com.agenda.data.db.DrawingDao
import com.agenda.data.model.DrawingStrokeEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DrawingRepositoryImpl @Inject constructor(
    private val drawingDao: DrawingDao
) : DrawingRepository {

    override fun getStrokesForDay(date: String): Flow<List<DrawingStrokeEntity>> =
        drawingDao.getStrokesForDay(date)

    override suspend fun insertStroke(stroke: DrawingStrokeEntity): Long =
        drawingDao.insertStroke(stroke)

    override suspend fun deleteStroke(stroke: DrawingStrokeEntity) =
        drawingDao.deleteStroke(stroke)

    override suspend fun deleteStrokeById(strokeId: Long) =
        drawingDao.deleteStrokeById(strokeId)

    override suspend fun getStrokesForDayOnce(date: String): List<DrawingStrokeEntity> =
        drawingDao.getStrokesForDayOnce(date)

    override suspend fun getNextOrderIndex(date: String): Int =
        (drawingDao.getMaxStrokeIndex(date) ?: -1) + 1

    override suspend fun getLastStrokeForDay(date: String): DrawingStrokeEntity? =
        drawingDao.getLastStrokeForDay(date)
}
