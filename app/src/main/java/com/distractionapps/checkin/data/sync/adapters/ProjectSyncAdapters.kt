package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.ProjectsDao
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.data.db.entity.ProjectNoteEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import com.distractionapps.checkin.data.sync.optStringOrNull
import com.distractionapps.checkin.data.sync.putOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectAdapter @Inject constructor(private val dao: ProjectsDao) : SyncAdapter<ProjectEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getProjectsChangedSince(cursor)
    override fun localId(row: ProjectEntity) = row.id
    override fun localCursor(row: ProjectEntity) = row.updatedAt
    override fun toRemoteJson(row: ProjectEntity): JSONObject = JSONObject()
        .put("id", row.id).put("name", row.name).put("icon", row.icon).putOrNull("color", row.color)
        .put("sort_order", row.sortOrder).put("columns", row.columns)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getProjectsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: ProjectEntity?) {
        dao.upsertProject(
            ProjectEntity(
                id = id, name = remote.getString("name"), icon = remote.optString("icon", ""),
                color = remote.optStringOrNull("color"), sortOrder = remote.optInt("sort_order"),
                columns = remote.getString("columns"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class ProjectLabelAdapter @Inject constructor(private val dao: ProjectsDao) : SyncAdapter<ProjectLabelEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getLabelsChangedSince(cursor)
    override fun localId(row: ProjectLabelEntity) = row.id
    override fun localCursor(row: ProjectLabelEntity) = row.updatedAt
    override fun toRemoteJson(row: ProjectLabelEntity): JSONObject = JSONObject()
        .put("id", row.id).put("project_id", row.projectId).put("name", row.name).put("color", row.color)
        .put("sort_order", row.sortOrder).put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getLabelsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: ProjectLabelEntity?) {
        dao.upsertLabel(
            ProjectLabelEntity(
                id = id, projectId = remote.getString("project_id"), name = remote.getString("name"),
                color = remote.getString("color"), sortOrder = remote.optInt("sort_order"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class ProjectNoteAdapter @Inject constructor(private val dao: ProjectsDao) : SyncAdapter<ProjectNoteEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getNotesChangedSince(cursor)
    override fun localId(row: ProjectNoteEntity) = row.id
    override fun localCursor(row: ProjectNoteEntity) = row.updatedAt
    override fun toRemoteJson(row: ProjectNoteEntity): JSONObject = JSONObject()
        .put("id", row.id).putOrNull("project_id", row.projectId).putOrNull("folder", row.folder)
        .put("title", row.title).put("body", row.body).put("sort_order", row.sortOrder)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getNotesByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: ProjectNoteEntity?) {
        dao.upsertNote(
            ProjectNoteEntity(
                id = id, projectId = remote.optStringOrNull("project_id"), folder = remote.optStringOrNull("folder"),
                title = remote.optString("title", ""), body = remote.optString("body", ""),
                sortOrder = remote.optInt("sort_order"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class TodoAdapter @Inject constructor(private val dao: ProjectsDao) : SyncAdapter<TodoEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getTodosChangedSince(cursor)
    override fun localId(row: TodoEntity) = row.id
    override fun localCursor(row: TodoEntity) = row.updatedAt
    override fun toRemoteJson(row: TodoEntity): JSONObject = JSONObject()
        .put("id", row.id).putOrNull("project_id", row.projectId).put("column_id", row.columnId)
        .put("title", row.title).putOrNull("label_ids", row.labelIds).putOrNull("color", row.color)
        .putOrNull("completed_at", row.completedAt).putOrNull("due_date", row.dueDate).putOrNull("note", row.note)
        .put("sort_order", row.sortOrder).putOrNull("created_at", row.createdAt)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getTodosByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: TodoEntity?) {
        dao.upsertTodo(
            TodoEntity(
                id = id, projectId = remote.optStringOrNull("project_id"), columnId = remote.getString("column_id"),
                title = remote.getString("title"), labelIds = remote.optStringOrNull("label_ids"),
                color = remote.optStringOrNull("color"), completedAt = remote.optStringOrNull("completed_at"),
                dueDate = remote.optStringOrNull("due_date"), note = remote.optStringOrNull("note"),
                sortOrder = remote.optInt("sort_order"),
                // Una fila sin fecha (cliente antiguo) no borra la que ya teníamos.
                createdAt = remote.optStringOrNull("created_at") ?: existing?.createdAt,
                updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}
