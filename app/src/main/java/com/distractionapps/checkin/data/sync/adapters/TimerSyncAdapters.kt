package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.TimersDao
import com.distractionapps.checkin.data.db.entity.TimerEntity
import com.distractionapps.checkin.data.db.entity.TimerRunEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import com.distractionapps.checkin.data.sync.optIntOrNull
import com.distractionapps.checkin.data.sync.optStringOrNull
import com.distractionapps.checkin.data.sync.putOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimerAdapter @Inject constructor(private val dao: TimersDao) : SyncAdapter<TimerEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getTimersChangedSince(cursor)
    override fun localId(row: TimerEntity) = row.id
    override fun localCursor(row: TimerEntity) = row.updatedAt
    override fun toRemoteJson(row: TimerEntity): JSONObject = JSONObject()
        .put("id", row.id).put("label", row.label).put("duration_seconds", row.durationSeconds)
        .putOrNull("color", row.color).put("sort_order", row.sortOrder).put("show_in_widget", row.showInWidget)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getTimersByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: TimerEntity?) {
        dao.upsertTimer(
            TimerEntity(
                id = id, label = remote.getString("label"), durationSeconds = remote.getInt("duration_seconds"),
                color = remote.optStringOrNull("color"), sortOrder = remote.optInt("sort_order"),
                showInWidget = remote.optBoolean("show_in_widget", false), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

/** `notificationId` nunca viaja (id de notificación del SO, local) — se preserva del local en un update. */
@Singleton
class TimerRunAdapter @Inject constructor(private val dao: TimersDao) : SyncAdapter<TimerRunEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getRunsChangedSince(cursor)
    override fun localId(row: TimerRunEntity) = row.id
    override fun localCursor(row: TimerRunEntity) = row.updatedAt
    override fun toRemoteJson(row: TimerRunEntity): JSONObject = JSONObject()
        .put("id", row.id).putOrNull("timer_id", row.timerId).put("label", row.label)
        .put("duration_seconds", row.durationSeconds).put("started_at", row.startedAt).put("ends_at", row.endsAt)
        .put("status", row.status).putOrNull("remaining_seconds", row.remainingSeconds).put("updated_at", row.updatedAt)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getRunsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: TimerRunEntity?) {
        dao.upsertRun(
            TimerRunEntity(
                id = id, timerId = remote.optStringOrNull("timer_id"), label = remote.getString("label"),
                durationSeconds = remote.getInt("duration_seconds"), startedAt = remote.getString("started_at"),
                endsAt = remote.getString("ends_at"), status = remote.getString("status"),
                remainingSeconds = remote.optIntOrNull("remaining_seconds"), notificationId = existing?.notificationId,
                updatedAt = remote.optString("updated_at"),
            ),
        )
    }
}
