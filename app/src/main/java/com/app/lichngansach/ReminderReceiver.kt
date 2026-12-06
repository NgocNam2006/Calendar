package com.app.lichngansach

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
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

        val eventId = intent.getStringExtra("event_id").orEmpty()
        val title = intent.getStringExtra("title") ?: "Nhắc nhở sự kiện"
        val note = intent.getStringExtra("note").orEmpty()
        val hour = intent.getIntExtra("hour", 8)
        val minute = intent.getIntExtra("minute", 0)
        val fullLabel = if (note.isNotBlank()) "$title — $note" else title

        triggerService(context, eventId, fullLabel, hour, minute)
    }

    companion object {
        const val ACTION_REMINDER = "com.app.lichngansach.ACTION_CALENDAR_REMINDER"

        fun triggerService(
            context: Context,
            eventId: String,
            label: String,
            hour: Int,
            minute: Int
        ) {
            val serviceIntent = Intent(context, AlarmService::class.java).apply {
                action = AlarmService.ACTION_START
                putExtra("is_calendar", true)
                putExtra("alarm_id", eventId)
                putExtra("label", label)
                putExtra("hour", hour)
                putExtra("minute", minute)
                putExtra("vibrate", true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }

        fun testNow(context: Context) {
            val now = LocalTime.now()
            triggerService(
                context = context,
                eventId = "test_${System.currentTimeMillis()}",
                label = "Kiểm tra thông báo sự kiện Lịch hoạt động thành công!",
                hour = now.hour,
                minute = now.minute
            )
        }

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
                putExtra("hour", hour)
                putExtra("minute", minute)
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
