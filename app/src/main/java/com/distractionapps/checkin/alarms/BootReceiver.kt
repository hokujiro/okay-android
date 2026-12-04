package com.distractionapps.checkin.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.distractionapps.checkin.data.repository.AlarmRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Android borra el registro de AlarmManager al reiniciar — hay que re-agendar cada alarma habilitada. */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmRepository: AlarmRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                alarmRepository.rearmAlarms()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
