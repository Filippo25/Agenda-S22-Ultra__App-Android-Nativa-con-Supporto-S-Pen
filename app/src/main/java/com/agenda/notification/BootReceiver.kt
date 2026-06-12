package com.agenda.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.agenda.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class BootReceiver : BroadcastReceiver() {

    private companion object {
        const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        // Riprogramma tutte le notifiche future dopo il riavvio
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                val tasks = db.taskDao().getTasksWithReminders(today)

                for (task in tasks) {
                    ReminderScheduler.scheduleReminder(context, task)
                }
            } catch (e: Exception) {
                // Senza catch un errore DB in un CoroutineScope senza handler
                // farebbe crashare l'app a ogni boot (crash-loop).
                Log.e(TAG, "Errore riprogrammazione promemoria post-boot: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
