package com.distractionapps.checkin.di

import androidx.hilt.work.HiltWorkerFactory
import com.distractionapps.checkin.data.repository.AlarmRepository
import com.distractionapps.checkin.data.repository.TimerRepository
import com.distractionapps.checkin.data.sync.SyncEngine
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** La clase Application no recibe inyección de campos automática con @HiltAndroidApp — se accede así. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppEntryPoint {
    fun alarmRepository(): AlarmRepository
    fun timerRepository(): TimerRepository
    fun projectRepository(): com.distractionapps.checkin.data.repository.ProjectRepository
    fun syncEngine(): SyncEngine
    fun autoSync(): com.distractionapps.checkin.data.sync.AutoSync
    fun workerFactory(): HiltWorkerFactory
    fun database(): com.distractionapps.checkin.data.db.CheckinDatabase
    fun widgetSnapshotBuilder(): com.distractionapps.checkin.widgets.WidgetSnapshotBuilder
}
