package com.app.lichngansach

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.LOCKED_BOOT_COMPLETED"
        ) {
            val storage = AppStorage(context)
            storage.load().events.filter { it.reminderEnabled }.forEach {
                schedule(context, it)
            }
            return
        }

        val serviceIntent = Intent(context, ReminderService::class.java).apply {
            putExtra("event_id", intent.getStringExtra("event_id").orEmpty())
            putExtra("title", intent.getStringExtra("title") ?: "Nhắc nhở sự kiện")
            putExtra("note", intent.getStringExtra("note").orEmpty())
            putExtra("time_text", intent.getStringExtra("time_text").orEmpty())
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.app.lichngansach.ACTION_CALENDAR_REMINDER"

        fun schedule(context: Context, event: CalendarEvent): Boolean {
            if (!event.reminderEnabled) {
                cancel(context, event.id)
                return false
            }

            val date = runCatching { LocalDate.parse(event.dateIso) }.getOrNull() ?: return false
            val hour = if (event.hasSpecificTime) event.hour else 8
            val minute = if (event.hasSpecificTime) event.minute else 0
            val targetTime = LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, hour, minute, 0)
            val triggerMillis = targetTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            if (triggerMillis <= System.currentTimeMillis()) return false

            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_REMINDER
                putExtra("event_id", event.id)
                putExtra("title", event.title)
                putExtra("note", event.note)
                putExtra("time_text", String.format("%02d:%02d", hour, minute))
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                event.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val showIntent = PendingIntent.getActivity(
                context,
                (event.id.hashCode() + 7) and 0x7FFFFFFF,
                Intent(context, MainActivity::class.java).apply { putExtra("open_tab", 0) },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

            if (canExact) {
                val ok = runCatching {
                    val info = AlarmManager.AlarmClockInfo(triggerMillis, showIntent)
                    alarmManager.setAlarmClock(info, pendingIntent)
                }.isSuccess
                if (ok) return true
            }

            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
            return false
        }

        fun cancel(context: Context, eventId: String) {
            runCatching {
                val intent = Intent(context, ReminderReceiver::class.java).apply {
                    action = ACTION_REMINDER
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    eventId.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                alarmManager.cancel(pendingIntent)
            }
        }
    }
}
