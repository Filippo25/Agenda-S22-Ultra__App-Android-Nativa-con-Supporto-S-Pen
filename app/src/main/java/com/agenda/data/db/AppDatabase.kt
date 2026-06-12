package com.agenda.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.agenda.data.model.DrawingStrokeEntity
import com.agenda.data.model.EventEntity
import com.agenda.data.model.EventOverrideEntity
import com.agenda.data.model.GlobalNoteEntity
import com.agenda.data.model.NotepadStrokeEntity
import com.agenda.data.model.RecurrenceOverrideEntity
import com.agenda.data.model.TaskEntity

@Database(
    entities = [TaskEntity::class, DrawingStrokeEntity::class,
                GlobalNoteEntity::class, NotepadStrokeEntity::class,
                RecurrenceOverrideEntity::class,
                EventEntity::class, EventOverrideEntity::class],
    version = 5,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun drawingDao(): DrawingDao
    abstract fun globalNoteDao(): GlobalNoteDao
    abstract fun notepadStrokeDao(): NotepadStrokeDao
    abstract fun recurrenceOverrideDao(): RecurrenceOverrideDao
    abstract fun eventDao(): EventDao
    abstract fun eventOverrideDao(): EventOverrideDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Migrazione v1 -> v2: aggiunge colonna reminderOffsets (CSV multi-offset).
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderOffsets TEXT DEFAULT NULL")
            }
        }

        // Migrazione v3 -> v4: aggiunge colonne ricorrenza a tasks + tabella recurrence_overrides.
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceType TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceInterval INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceWeekdays TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceWeekOfMonth INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceEndType TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceEndDate TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceEndCount INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceExceptions TEXT DEFAULT NULL")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS recurrence_overrides (
                        templateId INTEGER NOT NULL,
                        occurrenceDate TEXT NOT NULL,
                        isCompleted INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (templateId, occurrenceDate),
                        FOREIGN KEY (templateId) REFERENCES tasks(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurrence_overrides_templateId` ON recurrence_overrides(templateId)")
            }
        }

        // Migrazione v4 -> v5: aggiunge tabelle eventi + override per occorrenze.
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS events (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        dayDate TEXT NOT NULL,
                        time TEXT,
                        color INTEGER NOT NULL DEFAULT 0,
                        emoji TEXT,
                        notificationOffsets TEXT,
                        category TEXT NOT NULL DEFAULT 'NORMAL',
                        birthYear INTEGER,
                        recurrenceType TEXT,
                        recurrenceInterval INTEGER NOT NULL DEFAULT 1,
                        recurrenceWeekdays TEXT,
                        recurrenceWeekOfMonth INTEGER,
                        recurrenceEndType TEXT,
                        recurrenceEndDate TEXT,
                        recurrenceEndCount INTEGER,
                        recurrenceExceptions TEXT,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_events_dayDate` ON events(dayDate)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_events_recurrenceType` ON events(recurrenceType)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS event_overrides (
                        eventId INTEGER NOT NULL,
                        occurrenceDate TEXT NOT NULL,
                        isSkipped INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (eventId, occurrenceDate),
                        FOREIGN KEY (eventId) REFERENCES events(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_overrides_eventId` ON event_overrides(eventId)")
            }
        }

        // Migrazione v2 -> v3: aggiunge tabelle per il blocco note globale.
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS global_notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        textSize INTEGER NOT NULL DEFAULT 2,
                        textColor INTEGER NOT NULL DEFAULT 0,
                        emoji TEXT,
                        isCompleted INTEGER NOT NULL DEFAULT 0,
                        parentNoteId INTEGER,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS notepad_strokes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        pathData TEXT NOT NULL,
                        color INTEGER NOT NULL,
                        strokeWidth REAL NOT NULL,
                        orderIndex INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        // Singleton accessibile sia da Hilt che dal widget Glance
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "agenda_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
