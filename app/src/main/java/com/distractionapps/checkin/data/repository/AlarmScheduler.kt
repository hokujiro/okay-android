package com.distractionapps.checkin.data.repository

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.distractionapps.checkin.alarms.AlarmTriggerReceiver
import java.util.Date

class AlarmPermissionError(message: String) : Exception(message)

/** Capa fina sobre AlarmManager — agenda/cancela PendingIntents, uno por (alarmId, día). */
object AlarmScheduler {

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(AlarmManager::class.java)
        return manager.canScheduleExactAlarms()
    }

    private fun requestCodeForDay(alarmId: String, day: Int): Int = "$alarmId#$day".hashCode()
    private fun requestCodeForSnooze(alarmId: String): Int = "snooze#$alarmId".hashCode()

    private fun dayPendingIntent(context: Context, alarmId: String, day: Int): PendingIntent {
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            action = AlarmTriggerReceiver.ACTION_TRIGGER
            putExtra(AlarmTriggerReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmTriggerReceiver.EXTRA_DAY, day)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeForDay(alarmId, day),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun snoozePendingIntent(context: Context, alarmId: String): PendingIntent {
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            action = AlarmTriggerReceiver.ACTION_TRIGGER
            putExtra(AlarmTriggerReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmTriggerReceiver.EXTRA_DAY, -1)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeForSnooze(alarmId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun showIntent(context: Context): PendingIntent {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        return PendingIntent.getActivity(
            context, 0, launch ?: Intent(), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun scheduleDay(context: Context, alarmId: String, day: Int, at: Date) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val operation = dayPendingIntent(context, alarmId, day)
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(at.time, showIntent(context)), operation)
    }

    fun cancelDay(context: Context, alarmId: String, day: Int) {
        val manager = context.getSystemService(AlarmManager::class.java)
        manager.cancel(dayPendingIntent(context, alarmId, day))
    }

    fun cancelAllDays(context: Context, alarmId: String) {
        for (day in 0..6) cancelDay(context, alarmId, day)
    }

    fun scheduleSnooze(context: Context, alarmId: String, minutesFromNow: Int) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val at = System.currentTimeMillis() + minutesFromNow * 60_000L
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, snoozePendingIntent(context, alarmId))
    }

    fun cancelSnooze(context: Context, alarmId: String) {
        val manager = context.getSystemService(AlarmManager::class.java)
        manager.cancel(snoozePendingIntent(context, alarmId))
    }
}
