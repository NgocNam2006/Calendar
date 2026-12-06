package com.app.lichngansach

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.LOCKED_BOOT_COMPLETED" -> {
                val storage = AppStorage(context)
                storage.load().alarms.filter { it.enabled }.forEach {
                    AlarmScheduler.schedule(context, it)
                }
            }
            ACTION_DISMISS -> {
                stopAlert(context)
            }
            ACTION_TRIGGER -> {
                val alarmId = intent.getStringExtra("alarm_id").orEmpty()
                val label = intent.getStringExtra("label").orEmpty().ifBlank { "Báo thức" }
                val hour = intent.getIntExtra("hour", 7)
                val minute = intent.getIntExtra("minute", 0)
                val vibrate = intent.getBooleanExtra("vibrate", true)
                val ringtonePath = intent.getStringExtra("ringtone_path")

                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_START
                    putExtra("alarm_id", alarmId)
                    putExtra("label", label)
                    putExtra("hour", hour)
                    putExtra("minute", minute)
                    putExtra("vibrate", vibrate)
                    putExtra("ringtone_path", ringtonePath)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }

                val storage = AppStorage(context)
                val state = storage.load()
                val target = state.alarms.find { it.id == alarmId }
                if (target != null) {
                    if (target.repeatDays.isNotEmpty()) {
                        AlarmScheduler.schedule(context, target)
                    } else {
                        val updated = state.alarms.map {
                            if (it.id == alarmId) it.copy(enabled = false) else it
                        }
                        storage.save(state.copy(alarms = updated))
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER = "com.app.lichngansach.ALARM_TRIGGER"
        const val ACTION_DISMISS = "com.app.lichngansach.ALARM_DISMISS"

        fun stopAlert(context: Context) {
            runCatching {
                val stopIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_STOP
                }
                context.startService(stopIntent)
            }
        }
    }
}

object AlarmScheduler {
    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    fun nextTriggerTime(alarm: AlarmItem): LocalDateTime {
        val now = LocalDateTime.now()
        val base = now.withHour(alarm.hour).withMinute(alarm.minute).withSecond(0).withNano(0)
        if (alarm.repeatDays.isEmpty()) {
            return if (base.isAfter(now)) base else base.plusDays(1)
        }
        for (offset in 0..7) {
            val candidate = base.plusDays(offset.toLong())
            if (alarm.repeatDays.contains(candidate.dayOfWeek.value) && candidate.isAfter(now)) {
                return candidate
            }
        }
        return base.plusDays(1)
    }

    fun remainingText(alarm: AlarmItem): String {
        val target = nextTriggerTime(alarm)
        val minutes = Duration.between(LocalDateTime.now(), target).toMinutes().coerceAtLeast(1)
        val days = minutes / (60 * 24)
        val hours = (minutes % (60 * 24)) / 60
        val mins = minutes % 60
        return buildString {
            append("Báo thức sau ")
            if (days > 0) append("$days ngày ")
            if (hours > 0) append("$hours giờ ")
            append("$mins phút")
        }
    }

    fun schedule(context: Context, alarm: AlarmItem): Boolean {
        if (!alarm.enabled) {
            cancel(context, alarm.id)
            return true
        }
        val triggerMillis = nextTriggerTime(alarm)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER
            putExtra("alarm_id", alarm.id)
            putExtra("label", alarm.label)
            putExtra("hour", alarm.hour)
            putExtra("minute", alarm.minute)
            putExtra("vibrate", alarm.vibrate)
            putExtra("ringtone_path", alarm.ringtonePath)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.hashCode() + 1,
            Intent(context, MainActivity::class.java).apply { putExtra("open_tab", 2) },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (canScheduleExact(context)) {
            val exactResult = runCatching {
                val info = AlarmManager.AlarmClockInfo(triggerMillis, showIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
            }
            if (exactResult.isSuccess) return true
        }

        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
        return false
    }

    fun cancel(context: Context, alarmId: String) {
        runCatching {
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_TRIGGER
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                alarmId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(pendingIntent)
        }
    }
}
