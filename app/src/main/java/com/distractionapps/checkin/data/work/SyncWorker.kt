package com.distractionapps.checkin.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.Constraints
import com.distractionapps.checkin.data.sync.SyncEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Spec (features/background/syncTask.ts): sync cada ~15 min aunque la app esté cerrada — hoy sólo
 * para no dejar el estado local desactualizado por mucho tiempo (los widgets, que la usarían de
 * verdad, son Fase 5 y todavía no existen).
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncEngine: SyncEngine,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            syncEngine.runSync()
            Result.success()
        } catch (error: Exception) {
            Result.retry()
        }
    }
}

object SyncScheduler {
    private const val WORK_NAME = "checkin_periodic_sync"

    fun enqueuePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
