package com.distractionapps.checkin.data.repository

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import com.distractionapps.checkin.data.db.dao.TimersDao
import com.distractionapps.checkin.data.db.entity.TimerEntity
import com.distractionapps.checkin.data.db.entity.TimerRunEntity
import com.distractionapps.checkin.data.db.entity.TimerRunStatus
import com.distractionapps.checkin.domain.time.newId
import com.distractionapps.checkin.domain.time.nowIso
import com.distractionapps.checkin.domain.timers.formatDuration
import com.distractionapps.checkin.timers.TimerDoneReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

const val SYSTEM_TIMER_SOUND = "default"

@Singleton
class TimerRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: TimersDao,
) {
    private val prefs: SharedPreferences
        get() = context.getSharedPreferences("checkin_timers", Context.MODE_PRIVATE)

    fun getTimerSound(): String = prefs.getString(SOUND_KEY, SYSTEM_TIMER_SOUND) ?: SYSTEM_TIMER_SOUND
    fun setTimerSound(id: String) { prefs.edit().putString(SOUND_KEY, id).apply() }

    fun observeSavedTimers(): Flow<List<TimerEntity>> = dao.observeSavedTimers()
    fun observeRunningRuns(): Flow<List<TimerRunEntity>> = dao.observeRunningRuns()

    suspend fun createTimerPreset(label: String, durationSeconds: Int, showInWidget: Boolean = false): String {
        val id = newId()
        dao.upsertTimer(TimerEntity(id = id, label = label, durationSeconds = durationSeconds, showInWidget = showInWidget, updatedAt = nowIso()))
        return id
    }

    suspend fun removeTimerPreset(id: String) {
        val timer = dao.getTimer(id) ?: return
        dao.updateTimer(timer.copy(deleted = true, updatedAt = nowIso()))
    }

    suspend fun toggleShowInWidget(id: String, showInWidget: Boolean) {
        val timer = dao.getTimer(id) ?: return
        dao.updateTimer(timer.copy(showInWidget = showInWidget, updatedAt = nowIso()))
    }

    private fun requestCodeForRun(runId: String): Int = runId.hashCode()

    private fun donePendingIntent(runId: String, label: String): PendingIntent {
        val intent = Intent(context, TimerDoneReceiver::class.java).apply {
            action = TimerDoneReceiver.ACTION_TIMER_DONE
            putExtra(TimerDoneReceiver.EXTRA_RUN_ID, runId)
            putExtra(TimerDoneReceiver.EXTRA_LABEL, label)
            putExtra(TimerDoneReceiver.EXTRA_SOUND, getTimerSound())
        }
        return PendingIntent.getBroadcast(
            context, requestCodeForRun(runId), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun scheduleDoneAt(runId: String, label: String, atMillis: Long) {
        val manager = context.getSystemService(AlarmManager::class.java)
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, donePendingIntent(runId, label))
    }

    private fun cancelDone(runId: String, label: String) {
        val manager = context.getSystemService(AlarmManager::class.java)
        manager.cancel(donePendingIntent(runId, label))
    }

    private suspend fun scheduleAndInsertRun(label: String, durationSeconds: Int, timerId: String?): String {
        val runId = newId()
        val startedAt = Date()
        val endsAt = Date(startedAt.time + durationSeconds * 1000L)
        scheduleDoneAt(runId, label, endsAt.time)
        dao.upsertRun(
            TimerRunEntity(
                id = runId, timerId = timerId, label = label, durationSeconds = durationSeconds,
                startedAt = isoOf(startedAt), endsAt = isoOf(endsAt), status = TimerRunStatus.RUNNING,
                notificationId = requestCodeForRun(runId), updatedAt = nowIso(),
            ),
        )
        return runId
    }

    suspend fun startTimer(timerId: String) {
        val timer = dao.getTimer(timerId) ?: return
        scheduleAndInsertRun(timer.label, timer.durationSeconds, timer.id)
    }

    suspend fun startTimerForTask(timerId: String, taskTitle: String) {
        val timer = dao.getTimer(timerId) ?: return
        scheduleAndInsertRun(taskTitle, timer.durationSeconds, timer.id)
    }

    suspend fun startAdHocTimer(durationSeconds: Int, label: String?) {
        scheduleAndInsertRun(label ?: formatDuration(durationSeconds), durationSeconds, null)
    }

    suspend fun pauseTimerRun(runId: String) {
        val run = dao.getRun(runId) ?: return
        if (run.status != TimerRunStatus.RUNNING) return
        cancelDone(runId, run.label)
        val remaining = maxOf(0, Math.round((parseIso(run.endsAt).time - System.currentTimeMillis()) / 1000.0).toInt())
        dao.updateRun(run.copy(status = TimerRunStatus.PAUSED, remainingSeconds = remaining, notificationId = null, updatedAt = nowIso()))
    }

    suspend fun resumeTimerRun(runId: String) {
        val run = dao.getRun(runId) ?: return
        if (run.status != TimerRunStatus.PAUSED) return
        val remaining = maxOf(1, run.remainingSeconds ?: run.durationSeconds)
        val now = System.currentTimeMillis()
        val elapsed = maxOf(0, run.durationSeconds - remaining)
        scheduleDoneAt(runId, run.label, now + remaining * 1000L)
        dao.updateRun(
            run.copy(
                status = TimerRunStatus.RUNNING,
                startedAt = isoOf(Date(now - elapsed * 1000L)),
                endsAt = isoOf(Date(now + remaining * 1000L)),
                remainingSeconds = null,
                notificationId = requestCodeForRun(runId),
                updatedAt = nowIso(),
            ),
        )
    }

    suspend fun cancelTimerRun(runId: String) {
        val run = dao.getRun(runId) ?: return
        if (run.status == TimerRunStatus.RUNNING) cancelDone(runId, run.label)
        dao.updateRun(run.copy(status = TimerRunStatus.CANCELLED, updatedAt = nowIso()))
    }

    suspend fun markRunCompleted(runId: String) {
        val run = dao.getRun(runId) ?: return
        dao.updateRun(run.copy(status = TimerRunStatus.COMPLETED, updatedAt = nowIso()))
    }

    suspend fun sweepExpiredRuns() {
        val now = nowIsoUtcComparable()
        for (run in dao.getRunningRuns()) {
            if (run.endsAt <= now) dao.updateRun(run.copy(status = TimerRunStatus.COMPLETED, updatedAt = nowIso()))
        }
    }

    companion object {
        private const val SOUND_KEY = "timer_sound"
    }
}

private val isoFormatter = ThreadLocal.withInitial { java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") } }
private fun isoOf(date: Date): String = isoFormatter.get()!!.format(date)
private fun parseIso(iso: String): Date = isoFormatter.get()!!.parse(iso) ?: Date()
private fun nowIsoUtcComparable(): String = isoOf(Date())
