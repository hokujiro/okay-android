package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.RulesDao
import com.distractionapps.checkin.data.db.entity.RuleItemEntity
import com.distractionapps.checkin.data.db.entity.RuleItemLogEntity
import com.distractionapps.checkin.data.db.entity.RuleSheetEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import com.distractionapps.checkin.data.sync.optStringOrNull
import com.distractionapps.checkin.data.sync.putOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RuleSheetAdapter @Inject constructor(private val dao: RulesDao) : SyncAdapter<RuleSheetEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getSheetsChangedSince(cursor)
    override fun localId(row: RuleSheetEntity) = row.id
    override fun localCursor(row: RuleSheetEntity) = row.updatedAt
    override fun toRemoteJson(row: RuleSheetEntity): JSONObject = JSONObject()
        .put("id", row.id).put("name", row.name).put("icon", row.icon).put("sort_order", row.sortOrder)
        .putOrNull("pinned_at", row.pinnedAt).putOrNull("days_of_week", row.daysOfWeek)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getSheetsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: RuleSheetEntity?) {
        dao.upsertSheet(
            RuleSheetEntity(
                id = id, name = remote.getString("name"), icon = remote.optString("icon", ""),
                sortOrder = remote.optInt("sort_order"), pinnedAt = remote.optStringOrNull("pinned_at"),
                daysOfWeek = remote.optStringOrNull("days_of_week"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class RuleItemAdapter @Inject constructor(private val dao: RulesDao) : SyncAdapter<RuleItemEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getItemsChangedSince(cursor)
    override fun localId(row: RuleItemEntity) = row.id
    override fun localCursor(row: RuleItemEntity) = row.updatedAt
    override fun toRemoteJson(row: RuleItemEntity): JSONObject = JSONObject()
        .put("id", row.id).put("sheet_id", row.sheetId).put("text", row.text).put("sort_order", row.sortOrder)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getItemsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: RuleItemEntity?) {
        dao.upsertItem(
            RuleItemEntity(
                id = id, sheetId = remote.getString("sheet_id"), text = remote.getString("text"),
                sortOrder = remote.optInt("sort_order"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class RuleItemLogAdapter @Inject constructor(private val dao: RulesDao) : SyncAdapter<RuleItemLogEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getItemLogsChangedSince(cursor)
    override fun localId(row: RuleItemLogEntity) = row.id
    override fun localCursor(row: RuleItemLogEntity) = row.updatedAt
    override fun toRemoteJson(row: RuleItemLogEntity): JSONObject = JSONObject()
        .put("id", row.id).put("item_id", row.itemId).put("date", row.date).put("intensity", row.intensity)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getItemLogsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: RuleItemLogEntity?) {
        dao.upsertLog(
            RuleItemLogEntity(
                id = id, itemId = remote.getString("item_id"), date = remote.getString("date"),
                intensity = remote.optInt("intensity", 1), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}
