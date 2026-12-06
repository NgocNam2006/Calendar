package com.app.lichngansach

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import java.io.File

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val isCalendarEvent = intent?.getBooleanExtra("is_calendar", false) ?: false
        val alarmId = intent?.getStringExtra("alarm_id").orEmpty()
        val label = intent?.getStringExtra("label").orEmpty().ifBlank {
            if (isCalendarEvent) "Nhắc nhở sự kiện" else "Báo thức"
        }
        val hour = intent?.getIntExtra("hour", 7) ?: 7
        val minute = intent?.getIntExtra("minute", 0) ?: 0
        val vibrate = intent?.getBooleanExtra("vibrate", true) ?: true
        val ringtonePath = intent?.getStringExtra("ringtone_path")

        handler.removeCallbacksAndMessages(null)
        acquireWakeLock()
        promoteToForeground(isCalendarEvent, alarmId, label, hour, minute)
        startRingtone(ringtonePath, loop = !isCalendarEvent)
        if (vibrate) startVibration(loop = !isCalendarEvent)

        if (isCalendarEvent) {
            // Giữ dịch vụ sống 4 giây để phát chuông thông báo và hiển thị banner nổi, sau đó hạ xuống thông báo thường
            handler.postDelayed({
                stopRingtone()
                runCatching { vibrator?.cancel() }
                runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_DETACH)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(false)
                }
                stopSelf()
            }, 4000L)
        }

        return if (isCalendarEvent) START_NOT_STICKY else START_STICKY
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "lichngansach:AlarmWakeLock"
            ).apply {
                acquire(10 * 60 * 1000L)
            }
        }
    }

    private fun promoteToForeground(
        isCalendarEvent: Boolean,
        alarmId: String,
        label: String,
        hour: Int,
        minute: Int
    ) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = if (isCalendarEvent) CALENDAR_CHANNEL_ID else CHANNEL_ID
        val channelName = if (isCalendarEvent) "Nhắc nhở sự kiện Lịch" else "Chuông báo thức"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }

        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_STOP
            putExtra("alarm_id", alarmId)
        }
        val stopPending = PendingIntent.getService(
            this,
            999,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open_tab", if (isCalendarEvent) 0 else 2)
        }
        val openAppPending = PendingIntent.getActivity(
            this,
            if (isCalendarEvent) 997 else 998,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = String.format("%02d:%02d", hour, minute)
        val titleText = if (isCalendarEvent) "📅 Sự kiện lúc $timeText" else "⏰ Báo thức $timeText"
        val notifId = if (isCalendarEvent) ((alarmId.hashCode() and 0x7FFFFFFF) % 50000) + 10000 else NOTIF_ID

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(if (isCalendarEvent) android.R.drawable.ic_popup_reminder else android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titleText)
            .setContentText(label)
            .setStyle(NotificationCompat.BigTextStyle().bigText(label))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(!isCalendarEvent)
            .setAutoCancel(isCalendarEvent)
            .setContentIntent(openAppPending)
            .setFullScreenIntent(openAppPending, true)

        if (!isCalendarEvent) {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tắt báo thức", stopPending)
        }

        val notification = builder.build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                notifId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(notifId, notification)
        }
    }

    private fun startRingtone(ringtonePath: String?, loop: Boolean) {
        stopRingtone()
        runCatching {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            if (currentVol == 0) {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, (maxVol * 0.7).toInt().coerceAtLeast(1), 0)
            }
        }

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        var started = false
        if (!ringtonePath.isNullOrBlank()) {
            val file = File(ringtonePath)
            if (file.exists()) {
                runCatching {
                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        setAudioAttributes(audioAttrs)
                        isLooping = loop
                        prepare()
                        start()
                    }
                    started = true
                }
            }
        }

        if (!started) {
            runCatching {
                mediaPlayer?.release()
                val uri = if (loop) {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                } else {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                }
                if (uri != null) {
                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(applicationContext, uri)
                        setAudioAttributes(audioAttrs)
                        isLooping = loop
                        prepare()
                        start()
                    }
                }
            }
        }
    }

    private fun startVibration(loop: Boolean) {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            val pattern = if (loop) longArrayOf(0, 600, 400, 600, 400) else longArrayOf(0, 500, 250, 500)
            val repeatIndex = if (loop) 0 else -1
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, repeatIndex))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, repeatIndex)
            }
        }
    }

    private fun stopRingtone() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun stopAlarmAndSelf() {
        handler.removeCallbacksAndMessages(null)
        stopRingtone()
        runCatching { vibrator?.cancel() }
        vibrator = null
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopRingtone()
        runCatching { vibrator?.cancel() }
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.app.lichngansach.ALARM_SERVICE_START"
        const val ACTION_STOP = "com.app.lichngansach.ALARM_SERVICE_STOP"
        private const val CHANNEL_ID = "alarm_foreground_channel"
        private const val CALENDAR_CHANNEL_ID = "calendar_foreground_channel"
        private const val NOTIF_ID = 9001
    }
}
