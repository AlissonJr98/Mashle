package com.mashle.app.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.mashle.app.domain.reminder.ReminderScheduleCalculator
import com.mashle.app.domain.reminder.ReminderScheduler
import java.util.Calendar

/**
 * Agendador Android 100% local e gratuito usando AlarmManager (setAndAllowWhileIdle)
 * — não exige permissão restrita SCHEDULE_EXACT_ALARM nem servidor pago.
 */
class AndroidReminderScheduler(
    private val context: Context
) : ReminderScheduler {

    init {
        ensureNotificationChannel(context)
    }

    override fun schedule(hour: Int, minute: Int, daysOfWeek: Set<Int>) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val now = Calendar.getInstance()
        val todayTarget = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val currentDay = now.get(Calendar.DAY_OF_WEEK) // 1=Dom .. 7=Sáb
        val isTodayStillAhead = todayTarget.timeInMillis > now.timeInMillis + 15_000L
        val daysToAdd = ReminderScheduleCalculator.daysUntilNextTrigger(
            currentDayOfWeek = currentDay,
            isTodayTimeStillAhead = isTodayStillAhead,
            selectedDaysOfWeek = daysOfWeek
        )

        val triggerAt = todayTarget.apply { add(Calendar.DAY_OF_YEAR, daysToAdd) }.timeInMillis
        val pendingIntent = buildPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    override fun cancel() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context))
    }

    override fun sendTestNotification(): Boolean =
        MashleReminderReceiver.showReminderNotification(context = context, isTest = true)

    companion object {
        const val CHANNEL_ID = "mashle_reminders"
        const val ACTION_SHOW_REMINDER = "com.mashle.app.action.SHOW_REMINDER"
        private const val REQUEST_CODE = 42019

        fun buildPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MashleReminderReceiver::class.java).apply {
                action = ACTION_SHOW_REMINDER
            }
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun ensureNotificationChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lembretes de registro",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Lembretes locais do Mashle para manter sua rotina de peso e medidas."
            }
            manager.createNotificationChannel(channel)
        }
    }
}
