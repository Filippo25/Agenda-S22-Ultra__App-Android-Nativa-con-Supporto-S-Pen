package com.agenda.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.agenda.data.model.DrawingStrokeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DrawingDao {

    @Query("SELECT * FROM drawing_strokes WHERE dayDate = :date ORDER BY orderIndex ASC")
    fun getStrokesForDay(date: String): Flow<List<DrawingStrokeEntity>>

    @Insert
    suspend fun insertStroke(stroke: DrawingStrokeEntity): Long

    @Delete
    suspend fun deleteStroke(stroke: DrawingStrokeEntity)

    @Query("DELETE FROM drawing_strokes WHERE id = :strokeId")
    suspend fun deleteStrokeById(strokeId: Long)

    @Query("DELETE FROM drawing_strokes WHERE dayDate = :date")
    suspend fun deleteAllStrokesForDay(date: String)

    @Query("SELECT * FROM drawing_strokes WHERE dayDate = :date ORDER BY orderIndex ASC")
    suspend fun getStrokesForDayOnce(date: String): List<DrawingStrokeEntity>

    @Query("SELECT * FROM drawing_strokes")
    suspend fun getAllOnce(): List<DrawingStrokeEntity>

    @Query("SELECT MAX(orderIndex) FROM drawing_strokes WHERE dayDate = :date")
    suspend fun getMaxStrokeIndex(date: String): Int?

    @Query("SELECT * FROM drawing_strokes WHERE dayDate = :date ORDER BY orderIndex DESC LIMIT 1")
    suspend fun getLastStrokeForDay(date: String): DrawingStrokeEntity?

    // Svuota la tabella — usato dall'import backup dentro la transazione
    @Query("DELETE FROM drawing_strokes")
    suspend fun deleteAll()
}
