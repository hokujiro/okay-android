package com.distractionapps.checkin.domain.productivity

import org.json.JSONArray

private fun parseJsonStringArray(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.getString(it) }
    } catch (e: Exception) {
        emptyList()
    }
}

/**
 * gte: el valor cuenta como "productivo" si es >= targetValue. lte: inverso
 * (ej. "minutos en redes <=30"). Para `labels`, targetValue es un JSON array
 * de las opciones consideradas productivas.
 */
fun isProductiveEntry(metricType: String, comparator: String?, targetValue: String?, value: String): Boolean {
    if (metricType == "labels") {
        return parseJsonStringArray(targetValue).contains(value)
    }
    val numeric = value.toDoubleOrNull() ?: return false
    val target = targetValue?.toDoubleOrNull() ?: return false
    return if (comparator == "lte") numeric <= target else numeric >= target
}
