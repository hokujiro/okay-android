package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.HomeSectionsDao
import com.distractionapps.checkin.data.db.entity.HomeSectionEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/** Ids son slugs fijos compartidos por todo usuario — conflictTarget "user_id,id", ver SyncTables. */
@Singleton
class HomeSectionAdapter @Inject constructor(private val dao: HomeSectionsDao) : SyncAdapter<HomeSectionEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getSectionsChangedSince(cursor)
    override fun localId(row: HomeSectionEntity) = row.id
    override fun localCursor(row: HomeSectionEntity) = row.updatedAt
    override fun toRemoteJson(row: HomeSectionEntity): JSONObject = JSONObject()
        .put("id", row.id).put("sort_order", row.sortOrder).put("updated_at", row.updatedAt)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getSectionsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: HomeSectionEntity?) {
        dao.upsert(HomeSectionEntity(id = id, sortOrder = remote.optInt("sort_order"), updatedAt = remote.optString("updated_at")))
    }
}
