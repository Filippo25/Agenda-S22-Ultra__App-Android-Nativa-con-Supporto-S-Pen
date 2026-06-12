package com.agenda.data.backup

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.room.withTransaction
import com.agenda.data.db.AppDatabase
import com.agenda.data.db.DrawingDao
import com.agenda.data.db.EventDao
import com.agenda.data.db.EventOverrideDao
import com.agenda.data.db.GlobalNoteDao
import com.agenda.data.db.NotepadStrokeDao
import com.agenda.data.db.RecurrenceOverrideDao
import com.agenda.data.db.TaskDao
import com.agenda.data.preferences.SettingsDataStore
import com.agenda.notification.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao,
    private val drawingDao: DrawingDao,
    private val globalNoteDao: GlobalNoteDao,
    private val notepadStrokeDao: NotepadStrokeDao,
    private val overrideDao: RecurrenceOverrideDao,
    private val eventDao: EventDao,
    private val eventOverrideDao: EventOverrideDao,
    private val settingsDataStore: SettingsDataStore,
    private val database: AppDatabase,
    @ApplicationContext private val context: Context
) : BackupRepository {

    private val currentSchemaVersion = 5

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private fun versionCode(): Int = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode
        }
    } catch (_: PackageManager.NameNotFoundException) { 0 }

    private fun versionName(): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
    } catch (_: PackageManager.NameNotFoundException) { "unknown" }

    override suspend fun exportAll(): String = withContext(Dispatchers.IO) {
        val allTasks = taskDao.getAllOnce()
        val overrides = allTasks
            .filter { it.recurrenceType != null }
            .flatMap { overrideDao.getAllForTemplate(it.id).map { ov -> ov.toDto() } }
        val allEvents = eventDao.getAllOnce()
        val eventOverrides = allEvents
            .filter { it.recurrenceType != null }
            .flatMap { eventOverrideDao.getAllForEvent(it.id).map { ov -> ov.toDto() } }
        val backup = AppBackup(
            schemaVersion = currentSchemaVersion,
            appVersionCode = versionCode(),
            appVersionName = versionName(),
            exportedAtMillis = System.currentTimeMillis(),
            exportedAtIso = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            tasks = allTasks.map { it.toDto() },
            drawingStrokes = drawingDao.getAllOnce().map { it.toDto() },
            globalNotes = globalNoteDao.getAllOnce().map { it.toDto() },
            notepadStrokes = notepadStrokeDao.getAllOnce().map { it.toDto() },
            settings = settingsDataStore.snapshot(),
            recurrenceOverrides = overrides,
            events = allEvents.map { it.toDto() },
            eventOverrides = eventOverrides
        )
        json.encodeToString(backup)
    }

    override suspend fun importAll(jsonString: String): ImportResult = withContext(Dispatchers.IO) {
        val backup = try {
            json.decodeFromString<AppBackup>(jsonString)
        } catch (e: Exception) {
            return@withContext ImportResult.Error("File di backup non valido: ${e.message}")
        }

        // Accetta backup schemaVersion 3, 4 e 5; versioni precedenti non sono compatibili.
        if (backup.schemaVersion < 3 || backup.schemaVersion > currentSchemaVersion) {
            return@withContext ImportResult.IncompatibleSchema(backup.schemaVersion, currentSchemaVersion)
        }

        val currentTasksWithReminders = taskDao.getTasksWithReminders("1900-01-01")
        for (task in currentTasksWithReminders) {
            ReminderScheduler.cancelReminder(context, task)
        }

        // Svuotamento + insert nella STESSA transazione: se un insert fallisce,
        // il rollback ripristina i dati precedenti (nessuna perdita).
        try {
            database.withTransaction {
                taskDao.deleteAll()
                drawingDao.deleteAll()
                globalNoteDao.deleteAll()
                notepadStrokeDao.deleteAll()
                overrideDao.deleteAll()
                eventDao.deleteAll()
                eventOverrideDao.deleteAll()

                backup.tasks.forEach { taskDao.upsertTask(it.toEntity()) }
                backup.drawingStrokes.forEach { drawingDao.insertStroke(it.toEntity()) }
                backup.globalNotes.forEach { globalNoteDao.upsert(it.toEntity()) }
                backup.notepadStrokes.forEach { notepadStrokeDao.insertStroke(it.toEntity()) }
                backup.recurrenceOverrides.forEach { overrideDao.upsert(it.toEntity()) }
                // Importa eventi (schemaVersion >= 5); anti-duplicato per nome+data
                backup.events.forEach { dto ->
                    val count = eventDao.countByNameAndDate(dto.name, dto.dayDate, excludingId = -1)
                    if (count == 0) eventDao.upsert(dto.toEntity())
                }
                backup.eventOverrides.forEach { eventOverrideDao.upsert(it.toEntity()) }
            }
        } catch (e: Exception) {
            // Rollback avvenuto: i dati originali sono intatti, ma i reminder erano
            // gia' stati cancellati sopra — li riprogrammiamo dai dati superstiti.
            val survivingTasksWithReminders = taskDao.getTasksWithReminders("1900-01-01")
            for (task in survivingTasksWithReminders) {
                ReminderScheduler.scheduleReminder(context, task)
            }
            return@withContext ImportResult.Error("Importazione fallita: ${e.message}")
        }

        settingsDataStore.restoreFromSnapshot(backup.settings)

        val importedWithReminders = taskDao.getTasksWithReminders("1900-01-01")
        for (task in importedWithReminders) {
            ReminderScheduler.scheduleReminder(context, task)
        }

        ImportResult.Success
    }

    override suspend fun wipeEverything() = withContext(Dispatchers.IO) {
        val currentTasksWithReminders = taskDao.getTasksWithReminders("1900-01-01")
        for (task in currentTasksWithReminders) {
            ReminderScheduler.cancelReminder(context, task)
        }
        database.clearAllTables()
        settingsDataStore.clearAll()
    }
}
