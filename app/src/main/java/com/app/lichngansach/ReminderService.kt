package com.app.lichngansach

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat

class ReminderService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "lichngansach:CalendarReminderWakeLock"
        ).apply { acquire(10_000L) }

        try {
            val eventId = intent?.getStringExtra("event_id").orEmpty()
            val title = intent?.getStringExtra("title")?.ifBlank { "Nhắc nhở sự kiện" } ?: "Nhắc nhở sự kiện"
            val note = intent?.getStringExtra("note").orEmpty()
            val timeText = intent?.getStringExtra("time_text").orEmpty()

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "calendar_reminder_fg_channel"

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

            val openIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("open_tab", 0)
            }
            val openPending = PendingIntent.getActivity(
                this,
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

            val notification = NotificationCompat.Builder(this, channelId)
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

            val notifId = ((eventId.hashCode() and 0x7FFFFFFF) % 100000) + 20000

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE)
            } else {
                startForeground(notifId, notification)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_DETACH)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(false)
            }
        } finally {
            runCatching { if (wakeLock.isHeld) wakeLock.release() }
            stopSelf()
        }

        return START_NOT_STICKY
    }
}
