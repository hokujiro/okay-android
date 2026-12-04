package com.distractionapps.checkin.data.repository

import com.distractionapps.checkin.data.db.dao.RoutinesDao
import com.distractionapps.checkin.data.db.entity.RoutineEntity
import com.distractionapps.checkin.data.db.entity.RoutineLogEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskLogEntity
import com.distractionapps.checkin.domain.routines.RoutineLogStatus
import com.distractionapps.checkin.domain.routines.recomputeLogStatus
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.domain.time.newId
import com.distractionapps.checkin.domain.time.nowIso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineRepository @Inject constructor(private val dao: RoutinesDao) {

    fun observeActiveRoutines(): Flow<List<RoutineEntity>> = dao.observeActiveRoutines()

    fun observeArchivedRoutines(): Flow<List<RoutineEntity>> = dao.observeArchivedRoutines()

    fun observeRoutine(id: String): Flow<RoutineEntity?> = dao.observeRoutine(id)

    fun observeTasks(routineId: String): Flow<List<RoutineTaskEntity>> = dao.observeTasks(routineId)

    fun observeLogsInRange(routineId: String, fromDate: String, toDate: String): Flow<List<RoutineLogEntity>> =
        dao.observeLogsInRange(routineId, fromDate, toDate)

    data class MonthRoutineLog(
        val date: String,
        val routineId: String,
        val routineName: String,
        val routineIcon: String,
        val status: String,
        val checked: Int,
        val total: Int,
    )

    /** Para Productividad: fracción marcada/total de CADA rutina del mes (total = tareas vivas actuales). */
    suspend fun getMonthLogsWithCounts(fromDate: String, toDate: String): List<MonthRoutineLog> {
        val rows = dao.getLogsForMonthDetailed(fromDate, toDate)
        val liveTasksCache = mutableMapOf<String, Set<String>>()
        return rows.map { row ->
            val liveTaskIds = liveTasksCache.getOrPut(row.routineId) { dao.getLiveTasks(row.routineId).map { it.id }.toSet() }
            val checkedCount = dao.getTaskLogsForLog(row.logId).count { !it.deleted && it.checked && it.taskId in liveTaskIds }
            MonthRoutineLog(row.date, row.routineId, row.routineName, row.routineIcon, row.status, checkedCount, liveTaskIds.size)
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun observeTodayTaskLogs(routineId: String, today: String = dateKey()): Flow<List<RoutineTaskLogEntity>> =
        dao.observeLiveLogForDate(routineId, today).flatMapLatest { log ->
            if (log == null) flowOf(emptyList()) else dao.observeLiveTaskLogsForLog(log.id)
        }

    suspend fun createRoutine(name: String, icon: String = "", daysOfWeek: List<Int>? = null): String {
        val id = newId()
        val now = nowIso()
        dao.upsertRoutine(
            RoutineEntity(
                id = id,
                name = name,
                icon = icon,
                daysOfWeek = daysOfWeek?.let { JSONArray(it).toString() },
                createdAt = now,
                updatedAt = now,
            ),
        )
        return id
    }

    suspend fun updateRoutine(id: String, name: String, icon: String, daysOfWeek: List<Int>?) {
        val routine = dao.getRoutine(id) ?: return
        dao.upsertRoutine(routine.copy(name = name, icon = icon, daysOfWeek = daysOfWeek?.let { JSONArray(it).toString() }, updatedAt = nowIso()))
    }

    suspend fun renameRoutine(id: String, name: String) {
        val routine = dao.getRoutine(id) ?: return
        dao.upsertRoutine(routine.copy(name = name, updatedAt = nowIso()))
    }

    suspend fun setArchived(id: String, archived: Boolean) {
        val routine = dao.getRoutine(id) ?: return
        dao.upsertRoutine(routine.copy(active = !archived, updatedAt = nowIso()))
    }

    /** Borra la rutina y sus pasos; sus registros dejan de contar en análisis. */
    suspend fun deleteRoutine(id: String) {
        val routine = dao.getRoutine(id) ?: return
        val now = nowIso()
        dao.getLiveTasks(id).forEach { dao.upsertTask(it.copy(deleted = true, updatedAt = now)) }
        dao.upsertRoutine(routine.copy(deleted = true, updatedAt = now))
    }

    suspend fun setPinned(id: String, pinned: Boolean) {
        val routine = dao.getRoutine(id) ?: return
        dao.upsertRoutine(routine.copy(pinnedAt = if (pinned) nowIso() else null, updatedAt = nowIso()))
    }

    /** Para el tile de Hoy: "{checked}/{total}" de hoy. */
    suspend fun todayCounts(routineId: String, today: String = dateKey()): Pair<Int, Int> {
        val tasks = dao.getLiveTasks(routineId)
        val log = dao.findLogForDate(routineId, today)
        val checkedCount = if (log == null || log.deleted) {
            0
        } else {
            dao.getTaskLogsForLog(log.id).count { !it.deleted && it.checked }
        }
        return checkedCount to tasks.size
    }

    suspend fun setSortOrder(id: String, sortOrder: Int) {
        val routine = dao.getRoutine(id) ?: return
        dao.upsertRoutine(routine.copy(sortOrder = sortOrder, updatedAt = nowIso()))
    }

    suspend fun addTask(routineId: String, title: String, sortOrder: Int, symbol: String = "", timerId: String? = null): String {
        val id = newId()
        dao.upsertTask(
            RoutineTaskEntity(
                id = id,
                routineId = routineId,
                title = title,
                symbol = symbol,
                timerId = timerId,
                sortOrder = sortOrder,
                updatedAt = nowIso(),
            ),
        )
        return id
    }

    suspend fun updateTask(task: RoutineTaskEntity, title: String, symbol: String, timerId: String?) {
        dao.upsertTask(task.copy(title = title, symbol = symbol, timerId = timerId, updatedAt = nowIso()))
    }

    suspend fun removeTask(task: RoutineTaskEntity) {
        dao.upsertTask(task.copy(deleted = true, updatedAt = nowIso()))
    }

    /**
     * Spec §2 (toggleTodayTask): busca o crea el routine_log de hoy (reviviendo
     * uno borrado), alterna el routine_task_log de la tarea, y recalcula el
     * status del log (o lo borra si quedó en 0 marcadas).
     */
    suspend fun toggleTodayTask(routineId: String, taskId: String, today: String = dateKey()) {
        val now = nowIso()
        val existingLog = dao.findLogForDate(routineId, today)
        val log = when {
            existingLog == null -> RoutineLogEntity(
                id = newId(), routineId = routineId, date = today, status = "partial", updatedAt = now,
            )
            existingLog.deleted -> existingLog.copy(deleted = false, status = "partial", updatedAt = now)
            else -> existingLog
        }
        if (existingLog == null || existingLog.deleted) {
            dao.upsertLog(log)
        }

        val existingTaskLog = dao.findTaskLog(log.id, taskId)
        val taskLog = when {
            existingTaskLog == null -> RoutineTaskLogEntity(
                id = newId(), routineLogId = log.id, taskId = taskId, checked = true, checkedAt = now, updatedAt = now,
            )
            existingTaskLog.deleted -> existingTaskLog.copy(deleted = false, checked = true, checkedAt = now, updatedAt = now)
            else -> existingTaskLog.copy(
                checked = !existingTaskLog.checked,
                checkedAt = if (!existingTaskLog.checked) now else null,
                updatedAt = now,
            )
        }
        dao.upsertTaskLog(taskLog)

        recomputeStatus(routineId, log.id, now)
    }

    private suspend fun recomputeStatus(routineId: String, logId: String, updatedAt: String) {
        val liveTaskIds = dao.getLiveTasks(routineId).map { it.id }.toSet()
        val checkedTaskIds = dao.getTaskLogsForLog(logId)
            .filter { !it.deleted && it.checked }
            .map { it.taskId }
            .toSet()
        val status = recomputeLogStatus(liveTaskIds, checkedTaskIds)
        if (status == null) {
            dao.softDeleteAllTaskLogsForLog(logId, updatedAt)
            dao.softDeleteLog(logId, updatedAt)
        } else {
            val log = dao.getLog(logId) ?: return
            dao.upsertLog(log.copy(status = status.toDbValue(), updatedAt = updatedAt))
        }
    }
}

private fun RoutineLogStatus.toDbValue(): String = when (this) {
    RoutineLogStatus.COMPLETE -> "complete"
    RoutineLogStatus.PARTIAL -> "partial"
}
