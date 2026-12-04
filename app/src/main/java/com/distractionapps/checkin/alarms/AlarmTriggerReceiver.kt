package com.distractionapps.checkin.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.distractionapps.checkin.data.repository.AlarmRepository
import com.distractionapps.checkin.domain.alarms.nextOccurrence
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

/** Dispara al sonar una ocurrencia (día concreto) de una alarma: re-agenda +7 días y arranca el servicio que suena. */
@AndroidEntryPoint
class AlarmTriggerReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmRepository: AlarmRepository

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(EXTRA_ALARM_ID) ?: return
        val day = intent.getIntExtra(EXTRA_DAY, -1)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarm = alarmRepository.getAlarm(alarmId)
                if (alarm == null || alarm.deleted || !alarm.enabled) return@launch

                if (day >= 0) {
                    val parts = alarm.time.split(":").map { it.toIntOrNull() ?: 0 }
                    val hour = parts.getOrElse(0) { 0 }
                    val minute = parts.getOrElse(1) { 0 }
                    com.distractionapps.checkin.data.repository.AlarmScheduler.scheduleDay(
                        context, alarmId, day, nextOccurrence(Date(), hour, minute, day),
                    )
                }

                val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
                    action = AlarmForegroundService.ACTION_RING
                    putExtra(AlarmForegroundService.EXTRA_ALARM_ID, alarm.id)
                    putExtra(AlarmForegroundService.EXTRA_LABEL, alarm.label)
                    putExtra(AlarmForegroundService.EXTRA_SOUND, alarm.sound)
                }
                context.startForegroundService(serviceIntent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER = "com.distractionapps.checkin.ALARM_TRIGGER"
        const val EXTRA_ALARM_ID = "alarmId"
        const val EXTRA_DAY = "day"
    }
}
