package com.distractionapps.checkin.data.repository

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import com.distractionapps.checkin.data.db.dao.AlarmsDao
import com.distractionapps.checkin.data.db.entity.AlarmEntity
import com.distractionapps.checkin.data.notifications.ensureAlarmChannel
import com.distractionapps.checkin.domain.alarms.daysOfWeekToJson
import com.distractionapps.checkin.domain.alarms.getNextAlarmOccurrence
import com.distractionapps.checkin.domain.alarms.nextOccurrence
import com.distractionapps.checkin.domain.alarms.parseDaysOfWeek
import com.distractionapps.checkin.domain.time.newId
import com.distractionapps.checkin.domain.time.nowIso
import kotlinx.coroutines.flow.Flow
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: AlarmsDao,
) {
    private val prefs: SharedPreferences
        get() = context.getSharedPreferences("checkin_alarms", Context.MODE_PRIVATE)

    init {
        ensureAlarmChannel(context)
    }

    fun observeAlarms(): Flow<List<AlarmEntity>> = dao.observeAlarms()
    fun observeAlarmsForRoutine(routineId: String): Flow<List<AlarmEntity>> = dao.observeAlarmsForRoutine(routineId)
    suspend fun getAlarm(id: String): AlarmEntity? = dao.getAlarm(id)

    suspend fun nextAlarmOccurrence(): Pair<AlarmEntity, Date>? = getNextAlarmOccurrence(dao.getEnabledAlarms())

    private fun ensureAuthorized() {
        if (!AlarmScheduler.canScheduleExactAlarms(context)) {
            throw AlarmPermissionError("La app no tiene permiso para poner alarmas.")
        }
    }

    private fun scheduleDays(alarmId: String, time: String, days: List<Int>) {
        val parts = time.split(":").map { it.toIntOrNull() ?: 0 }
        val hour = parts.getOrElse(0) { 0 }
        val minute = parts.getOrElse(1) { 0 }
        for (day in days) {
            AlarmScheduler.scheduleDay(context, alarmId, day, nextOccurrence(Date(), hour, minute, day))
        }
    }

    suspend fun createAlarm(label: String, time: String, days: List<Int>, routineId: String?, sound: String?): String {
        ensureAuthorized()
        val id = newId()
        scheduleDays(id, time, days)
        dao.upsert(
            AlarmEntity(
                id = id, label = label, time = time, daysOfWeek = daysOfWeekToJson(days),
                enabled = true, sound = sound, routineId = routineId, updatedAt = nowIso(),
            ),
        )
        return id
    }

    suspend fun updateAlarm(id: String, label: String, time: String, days: List<Int>, sound: String?, routineId: String?) {
        val existing = dao.getAlarm(id) ?: return
        AlarmScheduler.cancelAllDays(context, id)
        if (existing.enabled) {
            ensureAuthorized()
            scheduleDays(id, time, days)
        }
        dao.update(
            existing.copy(
                label = label, time = time, daysOfWeek = daysOfWeekToJson(days),
                sound = sound, routineId = routineId, updatedAt = nowIso(),
            ),
        )
    }

    suspend fun linkAlarmToRoutine(id: String, routineId: String?) {
        val existing = dao.getAlarm(id) ?: return
        dao.update(existing.copy(routineId = routineId, updatedAt = nowIso()))
    }

    suspend fun toggleAlarmEnabled(id: String) {
        val existing = dao.getAlarm(id) ?: return
        if (existing.enabled) {
            AlarmScheduler.cancelAllDays(context, id)
            AlarmScheduler.cancelSnooze(context, id)
            dao.update(existing.copy(enabled = false, updatedAt = nowIso()))
        } else {
            ensureAuthorized()
            scheduleDays(id, existing.time, parseDaysOfWeek(existing.daysOfWeek))
            dao.update(existing.copy(enabled = true, updatedAt = nowIso()))
        }
    }

    suspend fun removeAlarm(id: String) {
        val existing = dao.getAlarm(id) ?: return
        AlarmScheduler.cancelAllDays(context, id)
        AlarmScheduler.cancelSnooze(context, id)
        dao.update(existing.copy(deleted = true, enabled = false, updatedAt = nowIso()))
    }

    /** Llamar al arrancar la app: Android olvida las alarmas si se mata/force-stop la app. */
    suspend fun rearmAlarms() {
        for (alarm in dao.getEnabledAlarms()) {
            try {
                AlarmScheduler.cancelAllDays(context, alarm.id)
                scheduleDays(alarm.id, alarm.time, parseDaysOfWeek(alarm.daysOfWeek))
            } catch (_: Exception) {
                // Permiso revocado entre tanto; se reintentará en el próximo arranque.
            }
        }
    }

    /**
     * Tras un pull: `enabled`/el registro nativo nunca viajan por sync (son por dispositivo), así
     * que cada aparato debe (re)agendar por su cuenta una alarma que acaba de llegar — spec
     * (sync/reconcile.ts + alarms/repo.ts::reconcilePulledAlarm). No toca `updatedAt`.
     */
    suspend fun reconcilePulledAlarm(id: String) {
        AlarmScheduler.cancelAllDays(context, id)
        val row = dao.getAlarm(id) ?: return
        if (row.deleted || !row.enabled) return
        scheduleDays(id, row.time, parseDaysOfWeek(row.daysOfWeek))
    }

    suspend fun silenceAllAlarms() {
        val enabled = dao.getEnabledAlarms()
        for (alarm in enabled) {
            AlarmScheduler.cancelAllDays(context, alarm.id)
            AlarmScheduler.cancelSnooze(context, alarm.id)
            dao.update(alarm.copy(enabled = false))
        }
    }

    /** Spec: una restauración de backup/transferencia de teléfono apaga todas las alarmas por seguridad. */
    suspend fun silenceAlarmsOnFreshInstall() {
        val installedAt = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        }.getOrDefault(0L)
        val seen = if (prefs.contains(INSTALL_KEY)) prefs.getLong(INSTALL_KEY, 0L) else null
        val fresh = if (seen == null) System.currentTimeMillis() - installedAt < 24 * 60 * 60 * 1000 else seen != installedAt
        if (fresh) silenceAllAlarms()
        prefs.edit().putLong(INSTALL_KEY, installedAt).apply()
    }

    companion object {
        private const val INSTALL_KEY = "install_time"
    }
}
