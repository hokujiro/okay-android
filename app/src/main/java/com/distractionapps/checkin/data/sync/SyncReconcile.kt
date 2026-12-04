package com.distractionapps.checkin.data.sync

import com.distractionapps.checkin.data.repository.AlarmRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Spec (sync/reconcile.ts): hooks post-pull para tablas donde "escribir la fila" no basta. */
@Singleton
class SyncReconcile @Inject constructor(private val alarmRepository: AlarmRepository) {
    suspend fun afterPull(tableName: String, appliedIds: List<String>) {
        if (tableName != "alarms") return
        for (id in appliedIds) {
            try {
                alarmRepository.reconcilePulledAlarm(id)
            } catch (error: Exception) {
                android.util.Log.w("SyncReconcile", "alarm $id reconcile failed", error)
            }
        }
    }
}
