package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.CheckinsDao
import com.distractionapps.checkin.data.db.entity.CheckinAnswerEntity
import com.distractionapps.checkin.data.db.entity.CheckinCategoryEntity
import com.distractionapps.checkin.data.db.entity.CheckinPresetEntity
import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity
import com.distractionapps.checkin.data.db.entity.CheckinSessionEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import com.distractionapps.checkin.data.sync.optIntOrNull
import com.distractionapps.checkin.data.sync.optStringOrNull
import com.distractionapps.checkin.data.sync.putOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CheckinCategoryAdapter @Inject constructor(private val dao: CheckinsDao) : SyncAdapter<CheckinCategoryEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getCategoriesChangedSince(cursor)
    override fun localId(row: CheckinCategoryEntity) = row.id
    override fun localCursor(row: CheckinCategoryEntity) = row.updatedAt
    override fun toRemoteJson(row: CheckinCategoryEntity): JSONObject = JSONObject()
        .put("id", row.id).put("name", row.name).put("icon", row.icon).put("sort_order", row.sortOrder)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getCategoriesByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: CheckinCategoryEntity?) {
        dao.upsertCategory(
            CheckinCategoryEntity(
                id = id, name = remote.getString("name"), icon = remote.optString("icon", ""),
                sortOrder = remote.optInt("sort_order"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

/** Única tabla con `naturalKey` (questionKey) — ver SyncAdapter y SyncEngine. */
@Singleton
class CheckinQuestionAdapter @Inject constructor(private val dao: CheckinsDao) : SyncAdapter<CheckinQuestionEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getQuestionsChangedSince(cursor)
    override fun localId(row: CheckinQuestionEntity) = row.id
    override fun localCursor(row: CheckinQuestionEntity) = row.updatedAt
    override fun localNaturalKey(row: CheckinQuestionEntity) = row.questionKey
    override fun toRemoteJson(row: CheckinQuestionEntity): JSONObject = JSONObject()
        .put("id", row.id).put("question_key", row.questionKey).put("label", row.label)
        .putOrNull("short_label", row.shortLabel).put("log_format", row.logFormat).put("scale_type", row.scaleType)
        .putOrNull("scale_steps", row.scaleSteps).putOrNull("scale_min_label", row.scaleMinLabel)
        .putOrNull("scale_max_label", row.scaleMaxLabel).put("sort_order", row.sortOrder)
        .putOrNull("category_id", row.categoryId).put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getQuestionsByIds(ids).associateBy { it.id }
    override suspend fun findLocalByNaturalKeys(keys: List<String>) = dao.getQuestionsByKeys(keys).associateBy { it.questionKey }
    override suspend fun renameLocalId(oldId: String, newId: String) = dao.renameQuestionId(oldId, newId)
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: CheckinQuestionEntity?) {
        dao.upsertQuestion(
            CheckinQuestionEntity(
                id = id, questionKey = remote.getString("question_key"), label = remote.getString("label"),
                shortLabel = remote.optStringOrNull("short_label"), logFormat = remote.optString("log_format", "label_value"),
                scaleType = remote.getString("scale_type"), scaleSteps = remote.optIntOrNull("scale_steps"),
                scaleMinLabel = remote.optStringOrNull("scale_min_label"), scaleMaxLabel = remote.optStringOrNull("scale_max_label"),
                sortOrder = remote.optInt("sort_order"), categoryId = remote.optStringOrNull("category_id"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class CheckinPresetAdapter @Inject constructor(private val dao: CheckinsDao) : SyncAdapter<CheckinPresetEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getPresetsChangedSince(cursor)
    override fun localId(row: CheckinPresetEntity) = row.id
    override fun localCursor(row: CheckinPresetEntity) = row.updatedAt
    override fun toRemoteJson(row: CheckinPresetEntity): JSONObject = JSONObject()
        .put("id", row.id).put("question_key", row.questionKey).put("label", row.label).put("value", row.value)
        .putOrNull("color", row.color).put("sort_order", row.sortOrder)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getPresetsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: CheckinPresetEntity?) {
        dao.upsertPreset(
            CheckinPresetEntity(
                id = id, questionKey = remote.getString("question_key"), label = remote.getString("label"),
                value = remote.getString("value"), color = remote.optStringOrNull("color"),
                sortOrder = remote.optInt("sort_order"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class CheckinSessionAdapter @Inject constructor(private val dao: CheckinsDao) : SyncAdapter<CheckinSessionEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getSessionsChangedSince(cursor)
    override fun localId(row: CheckinSessionEntity) = row.id
    override fun localCursor(row: CheckinSessionEntity) = row.updatedAt
    override fun toRemoteJson(row: CheckinSessionEntity): JSONObject = JSONObject()
        .put("id", row.id).put("answered_at", row.answeredAt).put("created_at", row.createdAt)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getSessionsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: CheckinSessionEntity?) {
        dao.upsertSession(
            CheckinSessionEntity(
                id = id, answeredAt = remote.getString("answered_at"), createdAt = remote.getString("created_at"),
                updatedAt = remote.optString("updated_at"), deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

/** `photoUri` nunca viaja (fotos no sincronizadas aún) — se preserva del local en un update. */
@Singleton
class CheckinAnswerAdapter @Inject constructor(private val dao: CheckinsDao) : SyncAdapter<CheckinAnswerEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getAnswersChangedSince(cursor)
    override fun localId(row: CheckinAnswerEntity) = row.id
    override fun localCursor(row: CheckinAnswerEntity) = row.updatedAt
    override fun toRemoteJson(row: CheckinAnswerEntity): JSONObject = JSONObject()
        .put("id", row.id).put("session_id", row.sessionId).put("question_key", row.questionKey).put("value", row.value)
        .put("is_preset", row.isPreset).putOrNull("custom_text", row.customText)
        .put("created_at", row.createdAt).put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getAnswersByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: CheckinAnswerEntity?) {
        dao.upsertAnswer(
            CheckinAnswerEntity(
                id = id, sessionId = remote.getString("session_id"), questionKey = remote.getString("question_key"),
                value = remote.getString("value"), isPreset = remote.optBoolean("is_preset", true),
                customText = remote.optStringOrNull("custom_text"), photoUri = existing?.photoUri,
                createdAt = remote.optString("created_at"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}
