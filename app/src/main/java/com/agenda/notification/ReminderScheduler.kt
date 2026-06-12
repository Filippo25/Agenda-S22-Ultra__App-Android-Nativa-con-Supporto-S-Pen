package com.agenda.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.agenda.data.model.TaskEntity
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object ReminderScheduler {

    private const val TAG = "ReminderScheduler"

    /**
     * Genera un requestCode deterministico per la coppia (taskId, offset).
     * Usa bit masking invece di hashCode() per evitare collisioni:
     * - 20 bit bassi per taskId (fino a ~1M di task)
     * - 11 bit alti per offsetMinutes (fino a 2047 minuti = ~34 ore)
     * Due coppie diverse producono sempre codici diversi entro questi limiti.
     */
    internal fun requestCode(taskId: Long, offsetMinutes: Int): Int {
        val tidBits = (taskId and 0xFFFFF).toInt()
        val offBits = (offsetMinutes and 0x7FF) shl 20
        return tidBits or offBits
    }

    /**
     * Cancella eventuali alarm precedenti e riprogramma un alarm per ogni
     * offset selezionato. Se la task non ha reminderTime, non fa nulla.
     */
    fun scheduleReminder(context: Context, task: TaskEntity) {
        // Cancella tutti gli alarm esistenti per questa task prima di riprogrammare.
        cancelReminder(context, task)

        val reminderTime = task.reminderTime ?: return
        val offsets = task.effectiveOffsets().ifEmpty { listOf(0) }

        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            // Verifica permesso exact alarms (Android 12+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                Log.w(TAG, "Permesso SCHEDULE_EXACT_ALARM non concesso")
                return
            }

            val time = LocalTime.parse(reminderTime, DateTimeFormatter.ofPattern("HH:mm"))
            val date = LocalDate.parse(task.dayDate, DateTimeFormatter.ISO_LOCAL_DATE)
            val baseInstant = date.atTime(time).atZone(ZoneId.systemDefault())

            for (offset in offsets) {
                val triggerAt = baseInstant
                    .minusMinutes(offset.toLong())
                    .toInstant()
                    .toEpochMilli()

                // Non programmare notifiche nel passato
                if (triggerAt <= System.currentTimeMillis()) continue

                val intent = Intent(context, ReminderReceiver::class.java).apply {
                    putExtra("task_id", task.id)
                    putExtra("task_text", task.text)
                    putExtra("task_emoji", task.emoji ?: "")
                    putExtra("task_time", reminderTime)
                    putExtra("offset_minutes", offset)
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode(task.id, offset),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Impossibile programmare alarm: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Errore programmazione promemoria: ${e.message}")
        }
    }

    /**
     * Cancella tutti gli alarm associati alla task — uno per ogni offset salvato.
     */
    fun cancelReminder(context: Context, task: TaskEntity) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Lista degli offset da cancellare: usa sia i nuovi che il legacy, piu' "0" di sicurezza.
        val offsetsToCancel = (task.effectiveOffsets() + listOfNotNull(task.reminderOffset) + 0)
            .distinct()
        for (offset in offsetsToCancel) {
            val intent = Intent(context, ReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode(task.id, offset),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }

}
