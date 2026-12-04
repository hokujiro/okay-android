package com.distractionapps.checkin.domain.routines

import org.json.JSONArray

/** Spec §2 (schedule.ts). daysOfWeek es JSON de 0-6 (0=domingo); null/[] = todos los días. */
fun parseDaysOfWeek(raw: String?): List<Int> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.getInt(it) }
    } catch (e: Exception) {
        emptyList()
    }
}

fun isDueOn(daysOfWeek: String?, jsDay: Int): Boolean {
    val days = parseDaysOfWeek(daysOfWeek)
    return days.isEmpty() || days.contains(jsDay)
}
