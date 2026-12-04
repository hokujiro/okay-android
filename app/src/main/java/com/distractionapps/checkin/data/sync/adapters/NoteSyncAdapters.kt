package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.NotesDao
import com.distractionapps.checkin.data.db.entity.DayCaptionEntity
import com.distractionapps.checkin.data.db.entity.DayCommentEntity
import com.distractionapps.checkin.data.db.entity.NoteFolderEntity
import com.distractionapps.checkin.data.db.entity.NoteFolderItemEntity
import com.distractionapps.checkin.data.db.entity.NoteTagEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import com.distractionapps.checkin.data.sync.optStringOrNull
import com.distractionapps.checkin.data.sync.putOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/** `photoUris` nunca viaja (fotos no sincronizadas aún) — se preserva del local en un update. */
@Singleton
class DayCommentAdapter @Inject constructor(private val dao: NotesDao) : SyncAdapter<DayCommentEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getCommentsChangedSince(cursor)
    override fun localId(row: DayCommentEntity) = row.id
    override fun localCursor(row: DayCommentEntity) = row.updatedAt
    override fun toRemoteJson(row: DayCommentEntity): JSONObject = JSONObject()
        .put("id", row.id).put("date", row.date).putOrNull("title", row.title).put("comment", row.comment)
        .put("sort_order", row.sortOrder).put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getCommentsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: DayCommentEntity?) {
        dao.upsertComment(
            DayCommentEntity(
                id = id, date = remote.getString("date"), title = remote.optStringOrNull("title"),
                comment = remote.getString("comment"), sortOrder = remote.optInt("sort_order"),
                photoUris = existing?.photoUris, updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class DayCaptionAdapter @Inject constructor(private val dao: NotesDao) : SyncAdapter<DayCaptionEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getCaptionsChangedSince(cursor)
    override fun localId(row: DayCaptionEntity) = row.id
    override fun localCursor(row: DayCaptionEntity) = row.updatedAt
    override fun toRemoteJson(row: DayCaptionEntity): JSONObject = JSONObject()
        .put("id", row.id).put("date", row.date).put("caption", row.caption)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getCaptionsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: DayCaptionEntity?) {
        dao.upsertCaption(
            DayCaptionEntity(
                id = id, date = remote.getString("date"), caption = remote.getString("caption"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class NoteTagAdapter @Inject constructor(private val dao: NotesDao) : SyncAdapter<NoteTagEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getTagsChangedSince(cursor)
    override fun localId(row: NoteTagEntity) = row.id
    override fun localCursor(row: NoteTagEntity) = row.updatedAt
    override fun toRemoteJson(row: NoteTagEntity): JSONObject = JSONObject()
        .put("id", row.id).put("name", row.name).put("sort_order", row.sortOrder)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getTagsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: NoteTagEntity?) {
        dao.upsertTag(
            NoteTagEntity(
                id = id, name = remote.getString("name"), sortOrder = remote.optInt("sort_order"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class NoteFolderAdapter @Inject constructor(private val dao: NotesDao) : SyncAdapter<NoteFolderEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getFoldersChangedSince(cursor)
    override fun localId(row: NoteFolderEntity) = row.id
    override fun localCursor(row: NoteFolderEntity) = row.updatedAt
    override fun toRemoteJson(row: NoteFolderEntity): JSONObject = JSONObject()
        .put("id", row.id).put("name", row.name).put("sort_order", row.sortOrder).putOrNull("parent_id", row.parentId)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getFoldersByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: NoteFolderEntity?) {
        dao.upsertFolder(
            NoteFolderEntity(
                id = id, name = remote.getString("name"), sortOrder = remote.optInt("sort_order"),
                parentId = remote.optStringOrNull("parent_id"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class NoteFolderItemAdapter @Inject constructor(private val dao: NotesDao) : SyncAdapter<NoteFolderItemEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getFolderItemsChangedSince(cursor)
    override fun localId(row: NoteFolderItemEntity) = row.id
    override fun localCursor(row: NoteFolderItemEntity) = row.updatedAt
    override fun toRemoteJson(row: NoteFolderItemEntity): JSONObject = JSONObject()
        .put("id", row.id).put("note_id", row.noteId).put("folder_id", row.folderId)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getFolderItemsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: NoteFolderItemEntity?) {
        dao.upsertFolderItem(
            NoteFolderItemEntity(
                id = id, noteId = remote.getString("note_id"), folderId = remote.getString("folder_id"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}
