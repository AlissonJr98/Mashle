package com.mashle.app.reminder

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Receiver que exibe a notificação local de lembrete do Mashle e reagenda o próximo disparo
 * (inclusive após reinicialização do aparelho via BOOT_COMPLETED).
 */
class MashleReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(PREFERENCES_FILE_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("reminder_enabled", false)
        if (!enabled) return

        val hour = prefs.getInt("reminder_hour", 8).coerceIn(0, 23)
        val minute = prefs.getInt("reminder_minute", 0).coerceIn(0, 59)
        val days = prefs.getString("reminder_days", null)
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it in 1..7 }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: setOf(1, 2, 3, 4, 5, 6, 7)

        val scheduler = AndroidReminderScheduler(context)

        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            scheduler.schedule(hour, minute, days)
            return
        }

        if (intent.action == AndroidReminderScheduler.ACTION_SHOW_REMINDER) {
            showReminderNotification(context)
            // Agenda automaticamente a próxima ocorrência configurada
            scheduler.schedule(hour, minute, days)
        }
    }

    private fun showReminderNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        AndroidReminderScheduler.ensureNotificationChannel(context)
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(context, AndroidReminderScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Hora do seu check-in no Mashle!")
            .setContentText("Registre seu peso ou medidas de hoje para manter sua sequência firme.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .apply {
                if (contentPendingIntent != null) setContentIntent(contentPendingIntent)
            }
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val PREFERENCES_FILE_NAME = "mashle_preferences"
        const val NOTIFICATION_ID = 42020
    }
}
