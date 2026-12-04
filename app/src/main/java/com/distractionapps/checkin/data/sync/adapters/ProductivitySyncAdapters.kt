package com.distractionapps.checkin.data.sync.adapters

import com.distractionapps.checkin.data.db.dao.ProductivityDao
import com.distractionapps.checkin.data.db.entity.ProductivityEntryEntity
import com.distractionapps.checkin.data.db.entity.ProductivityMetricEntity
import com.distractionapps.checkin.data.sync.SyncAdapter
import com.distractionapps.checkin.data.sync.optIntOrNull
import com.distractionapps.checkin.data.sync.optStringOrNull
import com.distractionapps.checkin.data.sync.putOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/** `targetBool` del original no existe aquí (tipo de métrica booleana aún no implementado en Fase 1). */
@Singleton
class ProductivityMetricAdapter @Inject constructor(private val dao: ProductivityDao) : SyncAdapter<ProductivityMetricEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getMetricsChangedSince(cursor)
    override fun localId(row: ProductivityMetricEntity) = row.id
    override fun localCursor(row: ProductivityMetricEntity) = row.updatedAt
    override fun toRemoteJson(row: ProductivityMetricEntity): JSONObject = JSONObject()
        .put("id", row.id).put("name", row.name).put("metric_type", row.metricType)
        .putOrNull("target_value", row.targetValue).putOrNull("comparator", row.comparator)
        .putOrNull("scale_steps", row.scaleSteps).putOrNull("scale_min_label", row.scaleMinLabel)
        .putOrNull("scale_max_label", row.scaleMaxLabel).putOrNull("step_labels", row.stepLabels)
        .putOrNull("presets", row.presets).putOrNull("days_of_week", row.daysOfWeek)
        .put("sort_order", row.sortOrder).put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getMetricsByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: ProductivityMetricEntity?) {
        dao.upsertMetric(
            ProductivityMetricEntity(
                id = id, name = remote.getString("name"), metricType = remote.getString("metric_type"),
                targetValue = remote.optStringOrNull("target_value"), comparator = remote.optStringOrNull("comparator"),
                scaleSteps = remote.optIntOrNull("scale_steps"), scaleMinLabel = remote.optStringOrNull("scale_min_label"),
                scaleMaxLabel = remote.optStringOrNull("scale_max_label"), stepLabels = remote.optStringOrNull("step_labels"),
                presets = remote.optStringOrNull("presets"), daysOfWeek = remote.optStringOrNull("days_of_week"),
                sortOrder = remote.optInt("sort_order"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}

@Singleton
class ProductivityEntryAdapter @Inject constructor(private val dao: ProductivityDao) : SyncAdapter<ProductivityEntryEntity> {
    override suspend fun getLocalChangedSince(cursor: String) = dao.getEntriesChangedSince(cursor)
    override fun localId(row: ProductivityEntryEntity) = row.id
    override fun localCursor(row: ProductivityEntryEntity) = row.updatedAt
    override fun toRemoteJson(row: ProductivityEntryEntity): JSONObject = JSONObject()
        .put("id", row.id).put("metric_id", row.metricId).put("date", row.date).put("value", row.value)
        .put("updated_at", row.updatedAt).put("deleted", row.deleted)
    override suspend fun findLocalByIds(ids: List<String>) = dao.getEntriesByIds(ids).associateBy { it.id }
    override suspend fun applyRemote(id: String, remote: JSONObject, existing: ProductivityEntryEntity?) {
        dao.upsertEntry(
            ProductivityEntryEntity(
                id = id, metricId = remote.getString("metric_id"), date = remote.getString("date"),
                value = remote.getString("value"), updatedAt = remote.optString("updated_at"),
                deleted = remote.optBoolean("deleted", false),
            ),
        )
    }
}
