package com.distractionapps.checkin.alarms

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.distractionapps.checkin.data.notifications.ALARM_CHANNEL_ID
import com.distractionapps.checkin.data.notifications.ensureAlarmChannel
import com.distractionapps.checkin.data.repository.AlarmScheduler
import dagger.hilt.android.AndroidEntryPoint

/** Suena una alarma a pantalla completa: servicio en primer plano + audio en bucle + wake lock. */
@AndroidEntryPoint
class AlarmForegroundService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopRinging(intent.getStringExtra(EXTRA_ALARM_ID))
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val alarmId = intent.getStringExtra(EXTRA_ALARM_ID)
                if (alarmId != null) AlarmScheduler.scheduleSnooze(this, alarmId, SNOOZE_MINUTES)
                stopRinging(alarmId)
                return START_NOT_STICKY
            }
            else -> {
                val alarmId = intent?.getStringExtra(EXTRA_ALARM_ID) ?: return START_NOT_STICKY
                val label = intent.getStringExtra(EXTRA_LABEL) ?: "Alarma"
                val sound = intent.getStringExtra(EXTRA_SOUND)
                startRinging(alarmId, label, sound)
                return START_STICKY
            }
        }
    }

    private fun startRinging(alarmId: String, label: String, sound: String?) {
        ensureAlarmChannel(this)

        wakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "checkin:alarm")
            .apply { acquire(10 * 60 * 1000L) }

        val resName = (sound ?: DEFAULT_ALARM_SOUND).removeSuffix(".wav")
        val resId = resources.getIdentifier(resName, "raw", packageName)
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            isLooping = true
            if (resId != 0) {
                val afd = resources.openRawResourceFd(resId)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
            }
            prepare()
            start()
        }

        val ringIntent = Intent(this, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_LABEL, label)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, 0, ringIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopPendingIntent = actionPendingIntent(alarmId, ACTION_STOP, 1)
        val snoozePendingIntent = actionPendingIntent(alarmId, ACTION_SNOOZE, 2)

        val notification: Notification = NotificationCompat.Builder(this, ALARM_CHANNEL_ID)
            .setContentTitle("⏰ $label")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, "Posponer", snoozePendingIntent)
            .addAction(0, "Detener", stopPendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun actionPendingIntent(alarmId: String, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, AlarmForegroundService::class.java).apply {
            this.action = action
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getService(this, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun stopRinging(alarmId: String?) {
        mediaPlayer?.let { runCatching { it.stop() }; it.release() }
        mediaPlayer = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (alarmId != null) {
            sendBroadcast(Intent(ACTION_DISMISS_RING).setPackage(packageName).putExtra(EXTRA_ALARM_ID, alarmId))
        }
        stopSelf()
    }

    override fun onDestroy() {
        mediaPlayer?.let { runCatching { it.stop() }; it.release() }
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    companion object {
        const val ACTION_RING = "com.distractionapps.checkin.ALARM_RING"
        const val ACTION_STOP = "com.distractionapps.checkin.ALARM_STOP"
        const val ACTION_SNOOZE = "com.distractionapps.checkin.ALARM_SNOOZE"
        const val ACTION_DISMISS_RING = "com.distractionapps.checkin.ALARM_DISMISS_RING"
        const val EXTRA_ALARM_ID = "alarmId"
        const val EXTRA_LABEL = "label"
        const val EXTRA_SOUND = "sound"
        const val DEFAULT_ALARM_SOUND = "alarm_glass"
        const val SNOOZE_MINUTES = 9
        private const val NOTIFICATION_ID = 7001

        fun stopIntent(context: Context, alarmId: String) = Intent(context, AlarmForegroundService::class.java).apply {
            action = ACTION_STOP
            putExtra(EXTRA_ALARM_ID, alarmId)
        }

        fun snoozeIntent(context: Context, alarmId: String) = Intent(context, AlarmForegroundService::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
    }
}
