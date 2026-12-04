package com.distractionapps.checkin.timers

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.distractionapps.checkin.data.notifications.ensureTimerChannel
import com.distractionapps.checkin.data.repository.TimerRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** "Tiempo terminado": a diferencia de las alarmas, esto es sólo una notificación con sonido, no pantalla completa. */
@AndroidEntryPoint
class TimerDoneReceiver : BroadcastReceiver() {

    @Inject lateinit var timerRepository: TimerRepository

    override fun onReceive(context: Context, intent: Intent) {
        val runId = intent.getStringExtra(EXTRA_RUN_ID) ?: return
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Temporizador"
        val sound = intent.getStringExtra(EXTRA_SOUND) ?: "default"

        val channelId = ensureTimerChannel(context, sound)
        val notification = NotificationCompat.Builder(context, channelId)
            .setContentTitle("⏱️ $label")
            .setContentText("Tiempo terminado")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(runId.hashCode(), notification)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                timerRepository.markRunCompleted(runId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TIMER_DONE = "com.distractionapps.checkin.TIMER_DONE"
        const val EXTRA_RUN_ID = "runId"
        const val EXTRA_LABEL = "label"
        const val EXTRA_SOUND = "sound"
    }
}
