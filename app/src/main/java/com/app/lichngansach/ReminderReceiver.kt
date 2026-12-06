package com.app.lichngansach

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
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

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "lichngansach:ReminderWakeLock"
        ).apply { acquire(15_000L) }

        try {
            val eventId = intent.getStringExtra("event_id").orEmpty()
            val title = intent.getStringExtra("title") ?: "Nhắc nhở sự kiện"
            val note = intent.getStringExtra("note").orEmpty()
            val timeText = intent.getStringExtra("time_text").orEmpty()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "calendar_reminder_alarm_channel"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val channel = NotificationChannel(
                    channelId,
                    "Nhắc nhở sự kiện Lịch",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo nhắc nhở lịch trình và sự kiện"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 500, 250, 500)
                    setSound(soundUri, audioAttrs)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", 0)
            }
            val openPending = PendingIntent.getActivity(
                context,
                (eventId.hashCode() and 0x7FFFFFFF),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val contentBody = buildString {
                if (timeText.isNotBlank()) append("Lúc $timeText")
                if (note.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(note)
                }
                if (isEmpty()) append("Đã đến thời gian sự kiện trong lịch của bạn")
            }

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("📅 $title")
                .setContentText(contentBody)
                .setStyle(NotificationCompat.BigTextStyle().bigText(contentBody))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openPending)
                .setFullScreenIntent(openPending, true)
                .setAutoCancel(true)
                .build()

            val notifId = if (eventId.isNotBlank()) eventId.hashCode() else System.currentTimeMillis().toInt()
            manager.notify(notifId, notification)
        } finally {
            runCatching { if (wakeLock.isHeld) wakeLock.release() }
        }
    }

    companion object {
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
                action = "com.app.lichngansach.CALENDAR_REMINDER_${event.id}"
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
                    action = "com.app.lichngansach.CALENDAR_REMINDER_$eventId"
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
