package com.agenda.notification

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.agenda.AgendaApp
import com.agenda.MainActivity
import com.agenda.R

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("task_id", -1)
        val taskText = intent.getStringExtra("task_text") ?: "Promemoria"
        val taskEmoji = intent.getStringExtra("task_emoji") ?: ""
        val taskTime = intent.getStringExtra("task_time") ?: ""
        val offsetMinutes = intent.getIntExtra("offset_minutes", 0)

        // Title: orario · emoji + testo (es. "14:30 · 📌 Riunione team")
        val titleParts = buildList {
            if (taskTime.isNotEmpty()) add(taskTime)
            val body = if (taskEmoji.isNotEmpty()) "$taskEmoji $taskText" else taskText
            add(body)
        }
        val contentTitle = titleParts.joinToString(" · ")

        // Subtext: "tra 10 minuti", "tra 1 ora", oppure "ora" se offset=0
        val contentText = when {
            offsetMinutes <= 0 -> "Ora"
            offsetMinutes < 60 -> "Tra $offsetMinutes min"
            offsetMinutes % 60 == 0 -> {
                val h = offsetMinutes / 60
                if (h == 1) "Tra 1 ora" else "Tra $h ore"
            }
            else -> {
                val h = offsetMinutes / 60
                val m = offsetMinutes % 60
                "Tra ${h}h ${m}min"
            }
        }

        // Intent per aprire l'app al tap della notifica
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, taskId.toInt(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, AgendaApp.REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            // NotificationId univoco per ogni (taskId, offset) — cosi' non si sovrascrivono.
            // Riusa il codice deterministico dello scheduler (20 bit taskId + 11 bit offset):
            // a differenza di hashCode(), e' privo di collisioni entro i limiti documentati.
            val notificationId = ReminderScheduler.requestCode(taskId, offsetMinutes)
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permesso POST_NOTIFICATIONS non concesso
        }
    }
}
