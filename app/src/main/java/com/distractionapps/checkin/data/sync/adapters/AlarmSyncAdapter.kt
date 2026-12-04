package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.AlarmsDao
import com.distractionapps.checkin.data.db.entity.AlarmEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import com.distractionapps.checkin.data.sync.optStringOrNull
import com.distractionapps.checkin.data.sync.putOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * `enabled` nunca viaja — si una alarma suena es una decisión por dispositivo. Una fila nueva en
 * este dispositivo llega siempre apagada (insertDefault); una existente conserva su `enabled`
 * local en un update. El reagendado real ocurre después, en SyncReconcile.
 */
@Singleton
class AlarmAdapter @Inject constructor(private val dao: AlarmsDao) : SyncAdapter<AlarmEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getAlarmsChangedSince(cursor)
    override fun localId(row: AlarmEntity) = row.id
    override fun localCursor(row: AlarmEntity) = row.updatedAt
    override fun toRemoteJson(row: AlarmEntity): JSONObject = JSONObject()
        .put("id", row.id).put("label", row.label).put("time", row.time).put("days_of_week", row.daysOfWeek)
        .putOrNull("sound", row.sound).putOrNull("routine_id", row.routineId)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getAlarmsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: AlarmEntity?) {
        dao.upsert(
            AlarmEntity(
                id = id, label = remote.getString("label"), time = remote.getString("time"),
                daysOfWeek = remote.getString("days_of_week"), enabled = existing?.enabled ?: false,
                sound = remote.optStringOrNull("sound"), routineId = remote.optStringOrNull("routine_id"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}
