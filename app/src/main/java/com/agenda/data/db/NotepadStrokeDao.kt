package com.agenda.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.agenda.data.model.NotepadStrokeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotepadStrokeDao {

    @Query("SELECT * FROM notepad_strokes ORDER BY orderIndex ASC")
    fun observeAll(): Flow<List<NotepadStrokeEntity>>

    @Query("SELECT * FROM notepad_strokes ORDER BY orderIndex ASC")
    suspend fun getAllOnce(): List<NotepadStrokeEntity>

    @Insert
    suspend fun insertStroke(stroke: NotepadStrokeEntity): Long

    @Delete
    suspend fun deleteStroke(stroke: NotepadStrokeEntity)

    @Query("DELETE FROM notepad_strokes WHERE id = :strokeId")
    suspend fun deleteStrokeById(strokeId: Long)

    @Query("SELECT MAX(orderIndex) FROM notepad_strokes")
    suspend fun getMaxIndex(): Int?

    @Query("SELECT * FROM notepad_strokes ORDER BY orderIndex DESC LIMIT 1")
    suspend fun getLastStroke(): NotepadStrokeEntity?

    // Svuota la tabella — usato dall'import backup dentro la transazione
    @Query("DELETE FROM notepad_strokes")
    suspend fun deleteAll()
}
