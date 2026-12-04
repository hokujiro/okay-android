package com.distractionapps.checkin.data.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.provider.Settings

const val ALARM_CHANNEL_ID = "alarms"
const val TIMER_CHANNEL_PREFIX = "timer_"
const val SYSTEM_SOUND = "default"

/** Spec (notifications/setup.ts): canal "alarms" MAX, vibración [0,250,250,250], sin sonido propio (lo reproduce el servicio). */
fun ensureAlarmChannel(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java)
    if (manager.getNotificationChannel(ALARM_CHANNEL_ID) != null) return
    val channel = NotificationChannel(ALARM_CHANNEL_ID, "Alarmas", NotificationManager.IMPORTANCE_HIGH).apply {
        enableVibration(true)
        vibrationPattern = longArrayOf(0, 250, 250, 250)
        setSound(null, null)
    }
    manager.createNotificationChannel(channel)
}

/** Spec (timers/sound.ts::channelFor): un canal por sonido elegido, con atributos de stream "alarma". */
fun ensureTimerChannel(context: Context, soundId: String): String {
    val channelId = "$TIMER_CHANNEL_PREFIX${soundId.removeSuffix(".wav")}"
    val manager = context.getSystemService(NotificationManager::class.java)
    if (manager.getNotificationChannel(channelId) != null) return channelId

    val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    val soundUri: Uri = if (soundId == SYSTEM_SOUND) {
        Settings.System.DEFAULT_NOTIFICATION_URI
    } else {
        val resId = context.resources.getIdentifier(soundId.removeSuffix(".wav"), "raw", context.packageName)
        Uri.parse("android.resource://${context.packageName}/$resId")
    }
    val channel = NotificationChannel(channelId, "Temporizadores", NotificationManager.IMPORTANCE_HIGH).apply {
        setSound(soundUri, attributes)
    }
    manager.createNotificationChannel(channel)
    return channelId
}
