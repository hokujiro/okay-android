package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.SocialDao
import com.distractionapps.checkin.data.db.entity.SocialContactEntity
import com.distractionapps.checkin.data.db.entity.SocialLogEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import com.distractionapps.checkin.data.sync.optStringOrNull
import com.distractionapps.checkin.data.sync.putOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SocialContactAdapter @Inject constructor(private val dao: SocialDao) : SyncAdapter<SocialContactEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getContactsChangedSince(cursor)
    override fun localId(row: SocialContactEntity) = row.id
    override fun localCursor(row: SocialContactEntity) = row.updatedAt
    override fun toRemoteJson(row: SocialContactEntity): JSONObject = JSONObject()
        .put("id", row.id).put("name", row.name).put("symbol", row.symbol).put("sort_order", row.sortOrder)
        .put("active", row.active).putOrNull("folder", row.folder)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getContactsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: SocialContactEntity?) {
        dao.upsertContact(
            SocialContactEntity(
                id = id, name = remote.getString("name"), symbol = remote.optString("symbol", ""),
                sortOrder = remote.optInt("sort_order"), active = remote.optBoolean("active", true),
                folder = remote.optStringOrNull("folder"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class SocialLogAdapter @Inject constructor(private val dao: SocialDao) : SyncAdapter<SocialLogEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getLogsChangedSince(cursor)
    override fun localId(row: SocialLogEntity) = row.id
    override fun localCursor(row: SocialLogEntity) = row.updatedAt
    override fun toRemoteJson(row: SocialLogEntity): JSONObject = JSONObject()
        .put("id", row.id).put("contact_id", row.contactId).put("date", row.date).putOrNull("note", row.note)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getLogsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: SocialLogEntity?) {
        dao.upsertLog(
            SocialLogEntity(
                id = id, contactId = remote.getString("contact_id"), date = remote.getString("date"),
                note = remote.optStringOrNull("note"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}
