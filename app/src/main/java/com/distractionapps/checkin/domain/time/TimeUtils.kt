package com.distractionapps.checkin.domain.time

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * nowIso() en el original es hora LOCAL, no UTC ("yyyy-MM-ddTHH:mm:ss.SSS").
 * Se usa como cursor de sync y como "hora de respuesta" — mantenerlo así
 * aunque no sea lo más idiomático, para que Fase 3 (sync) no tenga que
 * reconciliar dos convenciones de reloj distintas. Ver spec §1.
 */
private val isoFormat = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US)
}
private val dateKeyFormat = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
}

fun nowIso(): String = isoFormat.get()!!.format(Date())

fun dateKey(date: Date = Date()): String = dateKeyFormat.get()!!.format(date)

fun newId(): String = UUID.randomUUID().toString()

/** 0=domingo..6=sábado, igual que Date.getDay() en JS. */
fun jsWeekday(calendar: Calendar = Calendar.getInstance()): Int =
    calendar.get(Calendar.DAY_OF_WEEK) - 1

fun addDays(date: Date, days: Int): Date {
    val cal = Calendar.getInstance()
    cal.time = date
    cal.add(Calendar.DAY_OF_MONTH, days)
    return cal.time
}

fun monthKeyOf(date: Date = Date()): String {
    val cal = Calendar.getInstance()
    cal.time = date
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun previousMonthKey(monthKey: String): String {
    val (year, month) = monthKey.split("-").map { it.toInt() }
    val cal = Calendar.getInstance()
    cal.set(year, month - 1, 1)
    cal.add(Calendar.MONTH, -1)
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun nextMonthKey(monthKey: String): String {
    val (year, month) = monthKey.split("-").map { it.toInt() }
    val cal = Calendar.getInstance()
    cal.set(year, month - 1, 1)
    cal.add(Calendar.MONTH, 1)
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun daysInMonth(monthKey: String): Int {
    val (year, month) = monthKey.split("-").map { it.toInt() }
    val cal = Calendar.getInstance()
    cal.set(year, month - 1, 1)
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
}

/** 0=lunes..6=domingo, para DotCalendar/HeatmapCalendar (spec UI: semana lun-first). */
fun firstWeekdayOffsetMondayFirst(monthKey: String): Int {
    val (year, month) = monthKey.split("-").map { it.toInt() }
    val cal = Calendar.getInstance()
    cal.set(year, month - 1, 1)
    val sundayFirst = cal.get(Calendar.DAY_OF_WEEK) // 1=domingo..7=sábado
    return (sundayFirst + 5) % 7
}

fun todayDayOfMonth(): Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
