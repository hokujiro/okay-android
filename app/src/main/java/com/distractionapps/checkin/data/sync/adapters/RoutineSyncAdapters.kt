package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.RoutinesDao
import com.distractionapps.checkin.data.db.entity.RoutineEntity
import com.distractionapps.checkin.data.db.entity.RoutineLogEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskLogEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import com.distractionapps.checkin.data.sync.optStringOrNull
import com.distractionapps.checkin.data.sync.putOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineAdapter @Inject constructor(private val dao: RoutinesDao) : SyncAdapter<RoutineEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getRoutinesChangedSince(cursor)
    override fun localId(row: RoutineEntity) = row.id
    override fun localCursor(row: RoutineEntity) = row.updatedAt
    override fun toRemoteJson(row: RoutineEntity): JSONObject = JSONObject()
        .put("id", row.id).put("name", row.name).put("icon", row.icon)
        .putOrNull("color", row.color).putOrNull("days_of_week", row.daysOfWeek)
        .put("sort_order", row.sortOrder).put("active", row.active)
        .putOrNull("pinned_at", row.pinnedAt).put("created_at", row.createdAt)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getRoutinesByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: RoutineEntity?) {
        dao.upsertRoutine(
            RoutineEntity(
                id = id, name = remote.getString("name"), icon = remote.optString("icon", ""),
                color = remote.optStringOrNull("color"), daysOfWeek = remote.optStringOrNull("days_of_week"),
                sortOrder = remote.optInt("sort_order"), active = remote.optBoolean("active", true),
                pinnedAt = remote.optStringOrNull("pinned_at"), createdAt = remote.optString("created_at"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class RoutineTaskAdapter @Inject constructor(private val dao: RoutinesDao) : SyncAdapter<RoutineTaskEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getTasksChangedSince(cursor)
    override fun localId(row: RoutineTaskEntity) = row.id
    override fun localCursor(row: RoutineTaskEntity) = row.updatedAt
    override fun toRemoteJson(row: RoutineTaskEntity): JSONObject = JSONObject()
        .put("id", row.id).put("routine_id", row.routineId).put("title", row.title).put("symbol", row.symbol)
        .putOrNull("timer_id", row.timerId).put("sort_order", row.sortOrder)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getTasksByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: RoutineTaskEntity?) {
        dao.upsertTask(
            RoutineTaskEntity(
                id = id, routineId = remote.getString("routine_id"), title = remote.getString("title"),
                symbol = remote.optString("symbol", ""), timerId = remote.optStringOrNull("timer_id"),
                sortOrder = remote.optInt("sort_order"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class RoutineLogAdapter @Inject constructor(private val dao: RoutinesDao) : SyncAdapter<RoutineLogEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getLogsChangedSince(cursor)
    override fun localId(row: RoutineLogEntity) = row.id
    override fun localCursor(row: RoutineLogEntity) = row.updatedAt
    override fun toRemoteJson(row: RoutineLogEntity): JSONObject = JSONObject()
        .put("id", row.id).put("routine_id", row.routineId).put("date", row.date).put("status", row.status)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getLogsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: RoutineLogEntity?) {
        dao.upsertLog(
            RoutineLogEntity(
                id = id, routineId = remote.getString("routine_id"), date = remote.getString("date"),
                status = remote.getString("status"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class RoutineTaskLogAdapter @Inject constructor(private val dao: RoutinesDao) : SyncAdapter<RoutineTaskLogEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getTaskLogsChangedSince(cursor)
    override fun localId(row: RoutineTaskLogEntity) = row.id
    override fun localCursor(row: RoutineTaskLogEntity) = row.updatedAt
    override fun toRemoteJson(row: RoutineTaskLogEntity): JSONObject = JSONObject()
        .put("id", row.id).put("routine_log_id", row.routineLogId).put("task_id", row.taskId)
        .put("checked", row.checked).putOrNull("checked_at", row.checkedAt)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getTaskLogsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: RoutineTaskLogEntity?) {
        dao.upsertTaskLog(
            RoutineTaskLogEntity(
                id = id, routineLogId = remote.getString("routine_log_id"), taskId = remote.getString("task_id"),
                checked = remote.optBoolean("checked", false), checkedAt = remote.optStringOrNull("checked_at"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}
