package com.distractionapps.checkin.domain.alarms

import com.distractionapps.checkin.data.db.entity.AlarmEntity
import com.distractionapps.checkin.domain.time.jsWeekday
import java.util.Calendar
import java.util.Date

/** Spec (alarms/schedule.ts::nextOccurrence): próxima vez que cae `targetJsDay` a las `hour:minute`, desde `now`. */
fun nextOccurrence(now: Date, hour: Int, minute: Int, targetJsDay: Int): Date {
    val candidate = Calendar.getInstance()
    candidate.time = now
    candidate.set(Calendar.HOUR_OF_DAY, hour)
    candidate.set(Calendar.MINUTE, minute)
    candidate.set(Calendar.SECOND, 0)
    candidate.set(Calendar.MILLISECOND, 0)
    var dayDiff = (targetJsDay - jsWeekday(Calendar.getInstance().apply { time = now }) + 7) % 7
    if (dayDiff == 0 && !candidate.time.after(now)) dayDiff = 7
    candidate.add(Calendar.DAY_OF_MONTH, dayDiff)
    return candidate.time
}

/** Spec (alarms/schedule.ts::getNextAlarmOccurrence): la más próxima entre todas las alarmas habilitadas. */
fun getNextAlarmOccurrence(alarms: List<AlarmEntity>, now: Date = Date()): Pair<AlarmEntity, Date>? {
    var best: Pair<AlarmEntity, Date>? = null
    for (alarm in alarms) {
        if (!alarm.enabled) continue
        val parts = alarm.time.split(":").map { it.toIntOrNull() ?: 0 }
        val hour = parts.getOrElse(0) { 0 }
        val minute = parts.getOrElse(1) { 0 }
        val days = parseDaysOfWeek(alarm.daysOfWeek)
        for (day in days) {
            val at = nextOccurrence(now, hour, minute, day)
            if (best == null || at.before(best!!.second)) best = alarm to at
        }
    }
    return best
}

fun parseDaysOfWeek(json: String): List<Int> =
    runCatching {
        org.json.JSONArray(json).let { array -> (0 until array.length()).map { array.getInt(it) } }
    }.getOrDefault(emptyList())

fun daysOfWeekToJson(days: List<Int>): String = org.json.JSONArray(days).toString()
