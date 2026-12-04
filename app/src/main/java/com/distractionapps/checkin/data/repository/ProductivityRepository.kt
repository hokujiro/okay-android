package com.distractionapps.checkin.data.repository

import com.distractionapps.checkin.data.db.dao.ProductivityDao
import com.distractionapps.checkin.data.db.entity.ProductivityEntryEntity
import com.distractionapps.checkin.data.db.entity.ProductivityMetricEntity
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.domain.time.newId
import com.distractionapps.checkin.domain.time.nowIso
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

/** gte: el valor cuenta como "productivo" si es >= targetValue. lte: inverso (ej. "minutos en redes <=30"). */
enum class ProductivityComparator { GTE, LTE }

@javax.inject.Singleton
class ProductivityRepository @javax.inject.Inject constructor(private val dao: ProductivityDao) {

    fun observeMetrics(): Flow<List<ProductivityMetricEntity>> = dao.observeMetrics()

    fun observeEntriesInRange(metricId: String, fromDate: String, toDate: String): Flow<List<ProductivityEntryEntity>> =
        dao.observeEntriesInRange(metricId, fromDate, toDate)

    suspend fun createMetric(
        name: String,
        metricType: String,
        targetValue: String?,
        comparator: ProductivityComparator,
        sortOrder: Int,
        scaleSteps: Int? = null,
        scaleMinLabel: String? = null,
        scaleMaxLabel: String? = null,
        stepLabels: List<String>? = null,
        presetLabels: List<String>? = null,
        daysOfWeek: List<Int>? = null,
    ): String {
        val id = newId()
        dao.upsertMetric(
            ProductivityMetricEntity(
                id = id,
                name = name,
                metricType = metricType,
                targetValue = targetValue,
                comparator = comparator.toDbValue(),
                scaleSteps = scaleSteps,
                scaleMinLabel = scaleMinLabel,
                scaleMaxLabel = scaleMaxLabel,
                stepLabels = stepLabels?.let { JSONArray(it).toString() },
                presets = presetLabels?.let { labels -> JSONArray(labels.map { mapOf("label" to it) }).toString() },
                daysOfWeek = daysOfWeek?.let { JSONArray(it).toString() },
                sortOrder = sortOrder,
                updatedAt = nowIso(),
            ),
        )
        return id
    }

    suspend fun removeMetric(metric: ProductivityMetricEntity) {
        dao.softDeleteMetric(metric.id, nowIso())
    }

    /** Único en (metric, date): reentrar un día actualiza en vez de duplicar. */
    suspend fun setEntry(metricId: String, value: String, date: String = dateKey()) {
        val now = nowIso()
        val existing = dao.findEntryForDate(metricId, date)
        val entity = existing?.copy(value = value, deleted = false, updatedAt = now)
            ?: ProductivityEntryEntity(id = newId(), metricId = metricId, date = date, value = value, updatedAt = now)
        dao.upsertEntry(entity)
    }
}

private fun ProductivityComparator.toDbValue(): String = when (this) {
    ProductivityComparator.GTE -> "gte"
    ProductivityComparator.LTE -> "lte"
}

fun parseStepLabels(raw: String?): List<String?> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { if (arr.isNull(it)) null else arr.getString(it) }
    } catch (e: Exception) {
        emptyList()
    }
}

fun parsePresetLabels(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.getJSONObject(it).optString("label") }
    } catch (e: Exception) {
        emptyList()
    }
}
