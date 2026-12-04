package com.distractionapps.checkin

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Configuration
import com.distractionapps.checkin.data.work.SyncScheduler
import com.distractionapps.checkin.di.AppEntryPoint
import dagger.hilt.EntryPoints
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class CheckinApplication : Application(), Configuration.Provider {
    private val entryPoint by lazy { EntryPoints.get(this, AppEntryPoint::class.java) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(entryPoint.workerFactory()).build()

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            // Android olvida las alarmas agendadas si la app es matada/force-stop,
            // y una restauración de backup podría traer alarmas encendidas que
            // este dispositivo nunca pidió — por eso en cada arranque, antes de
            // re-agendar nada, primero se apagan todas si la instalación cambió.
            entryPoint.alarmRepository().silenceAlarmsOnFreshInstall()
            entryPoint.alarmRepository().rearmAlarms()
            entryPoint.timerRepository().sweepExpiredRuns()
            // Spec (sync/engine.ts): disparadores "al abrir la app" y "al volver a foreground".
            entryPoint.projectRepository().darkenLegacyProjectColors()
            entryPoint.syncEngine().runSync()
            // Los que llegan con color vivo desde la web en este sync se corrigen y suben ya.
            if (entryPoint.projectRepository().darkenLegacyProjectColors()) entryPoint.syncEngine().runSync()
        }

        SyncScheduler.enqueuePeriodic(this)
        entryPoint.autoSync().start(appScope)
        // Los widgets leen una foto de los datos: se rehace cuando cambian sus tablas.
        entryPoint.widgetSnapshotBuilder().start(appScope)

        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    entryPoint.autoSync().onForeground(appScope)
                }

                override fun onStop(owner: LifecycleOwner) {
                    entryPoint.autoSync().onBackground()
                }
            },
        )
    }
}
