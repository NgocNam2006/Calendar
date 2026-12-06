package com.app.lichngansach

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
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

                startAlert(context, alarmId, label, hour, minute, vibrate, ringtonePath)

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
        private const val CHANNEL_ID = "alarm_clock_channel"
        private const val NOTIF_ID = 9001

        private var mediaPlayer: MediaPlayer? = null
        private var activeVibrator: Vibrator? = null

        fun startAlert(
            context: Context,
            alarmId: String,
            label: String,
            hour: Int,
            minute: Int,
            vibrate: Boolean,
            ringtonePath: String? = null
        ) {
            stopAlert(context)

            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            var playedCustom = false
            if (!ringtonePath.isNullOrBlank()) {
                val file = File(ringtonePath)
                if (file.exists()) {
                    runCatching {
                        mediaPlayer = MediaPlayer().apply {
                            setDataSource(file.absolutePath)
                            setAudioAttributes(audioAttrs)
                            isLooping = true
                            prepare()
                            start()
                        }
                        playedCustom = true
                    }
                }
            }

            if (!playedCustom) {
                runCatching {
                    mediaPlayer?.release()
                    val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

                    if (alarmUri != null) {
                        mediaPlayer = MediaPlayer().apply {
                            setDataSource(context.applicationContext, alarmUri)
                            setAudioAttributes(audioAttrs)
                            isLooping = true
                            prepare()
                            start()
                        }
                    }
                }
            }

            if (vibrate) {
                runCatching {
                    val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        vm.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    activeVibrator = vib
                    val pattern = longArrayOf(0, 600, 400, 600, 400)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(pattern, 0)
                    }
                }
            }

            runCatching {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Báo thức",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        setSound(null, null)
                    }
                    manager.createNotificationChannel(channel)
                }

                val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
                    action = ACTION_DISMISS
                    putExtra("alarm_id", alarmId)
                }
                val dismissPending = PendingIntent.getBroadcast(
                    context,
                    999,
                    dismissIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("open_tab", 2)
                }
                val openAppPending = PendingIntent.getActivity(
                    context,
                    998,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val timeText = String.format("%02d:%02d", hour, minute)
                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("Báo thức $timeText")
                    .setContentText(label)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setOngoing(true)
                    .setContentIntent(openAppPending)
                    .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tắt báo thức", dismissPending)
                    .setDeleteIntent(dismissPending)
                    .build()

                manager.notify(NOTIF_ID, notification)
            }
        }

        fun stopAlert(context: Context) {
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null

            runCatching {
                activeVibrator?.cancel()
            }
            activeVibrator = null

            runCatching {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(NOTIF_ID)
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
