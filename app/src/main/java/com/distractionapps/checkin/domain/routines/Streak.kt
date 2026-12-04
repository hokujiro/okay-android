package com.distractionapps.checkin.domain.routines

import com.distractionapps.checkin.domain.time.addDays
import com.distractionapps.checkin.domain.time.dateKey
import java.util.Date

/**
 * Spec §2 (streak.ts): cuenta días consecutivos hacia atrás desde hoy
 * presentes en [completeDays]. Si hoy no está todavía, no rompe una racha
 * construida en días previos: simplemente empieza a contar desde ayer.
 */
fun computeStreak(completeDays: Set<String>, today: Date = Date()): Int {
    var streak = 0
    var cursor = today
    val todayKey = dateKey(today)
    while (true) {
        val key = dateKey(cursor)
        if (!completeDays.contains(key)) {
            if (streak == 0 && key == todayKey) {
                cursor = addDays(cursor, -1)
                continue
            }
            break
        }
        streak += 1
        cursor = addDays(cursor, -1)
    }
    return streak
}
