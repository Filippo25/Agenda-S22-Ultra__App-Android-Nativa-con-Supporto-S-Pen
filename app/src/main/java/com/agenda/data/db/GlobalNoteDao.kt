package com.agenda.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.agenda.data.model.GlobalNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GlobalNoteDao {

    @Query("SELECT * FROM global_notes ORDER BY orderIndex ASC")
    fun observeAll(): Flow<List<GlobalNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: GlobalNoteEntity): Long

    @Update
    suspend fun update(note: GlobalNoteEntity)

    @Delete
    suspend fun delete(note: GlobalNoteEntity)

    @Query("UPDATE global_notes SET isCompleted = 1 WHERE id = :noteId")
    suspend fun complete(noteId: Long)

    @Query("UPDATE global_notes SET isCompleted = 0 WHERE id = :noteId")
    suspend fun uncomplete(noteId: Long)

    @Query("SELECT MAX(orderIndex) FROM global_notes")
    suspend fun getMaxOrderIndex(): Int?

    @Query("SELECT * FROM global_notes WHERE orderIndex = :rowIndex LIMIT 1")
    suspend fun getByRow(rowIndex: Int): GlobalNoteEntity?

    @Query("UPDATE global_notes SET orderIndex = :newIndex WHERE id = :noteId")
    suspend fun updateOrderIndex(noteId: Long, newIndex: Int)

    @Query("SELECT * FROM global_notes")
    suspend fun getAllOnce(): List<GlobalNoteEntity>

    // Svuota la tabella — usato dall'import backup dentro la transazione
    @Query("DELETE FROM global_notes")
    suspend fun deleteAll()
}
