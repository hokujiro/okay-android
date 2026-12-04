package com.distractionapps.checkin.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.ui.common.DayColorCalendar
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private const val DAY_MINUTES = 24 * 60
private val es = Locale.forLanguageTag("es")

/** "07:30" → 450; lo que no sea una hora, null. */
fun parseTimeAnswer(raw: String): Int? {
    val parts = raw.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    return if (h in 0..23 && m in 0..59) h * 60 + m else null
}

fun parseDateAnswer(raw: String): LocalDate? = runCatching { LocalDate.parse(raw.trim()) }.getOrNull()

/** Minutos del día (pueden pasar de 24h o bajar de 0 tras desenrollar) → "07:30". */
fun fmtClock(minutes: Double): String {
    val m = ((Math.round(minutes).toInt() % DAY_MINUTES) + DAY_MINUTES) % DAY_MINUTES
    return "%02d:%02d".format(m / 60, m % 60)
}

/**
 * Las horas dan la vuelta a medianoche: acostarse a las 23:30 y a las 00:30 son
 * una hora de diferencia, no 23. Se toma la media circular y cada hora se
 * coloca a menos de 12h de ella, así medias, mínimos y la gráfica salen bien.
 */
fun unwrapTimes(minutes: List<Int>): List<Double> {
    if (minutes.isEmpty()) return emptyList()
    val angles = minutes.map { it * 2 * Math.PI / DAY_MINUTES }
    val mean = atan2(angles.sumOf { sin(it) }, angles.sumOf { cos(it) }).let { if (it < 0) it + 2 * Math.PI else it } * DAY_MINUTES / (2 * Math.PI)
    return minutes.map { v ->
        when {
            v - mean > DAY_MINUTES / 2 -> v - DAY_MINUTES.toDouble()
            mean - v > DAY_MINUTES / 2 -> v + DAY_MINUTES.toDouble()
            else -> v.toDouble()
        }
    }
}

data class TimeStats(val perDay: Map<String, String>, val points: List<Pair<Int, Double>>, val average: Double, val earliest: Double, val latest: Double, val count: Int)

/** Por día del mes: la hora apuntada (la media si hubo varias). */
fun timeStats(answers: List<StatsAnswer>): TimeStats {
    val parsed = answers.mapNotNull { a -> parseTimeAnswer(a.value)?.let { a.answeredAt.take(10) to it } }
    val unwrapped = unwrapTimes(parsed.map { it.second })
    val byDay = parsed.map { it.first }.zip(unwrapped).groupBy({ it.first }, { it.second }).mapValues { it.value.average() }
    val points = byDay.mapNotNull { (date, v) -> date.takeLast(2).toIntOrNull()?.let { it to v } }.sortedBy { it.first }
    return TimeStats(
        perDay = byDay.mapValues { fmtClock(it.value) },
        points = points,
        average = if (unwrapped.isEmpty()) 0.0 else unwrapped.average(),
        earliest = unwrapped.minOrNull() ?: 0.0,
        latest = unwrapped.maxOrNull() ?: 0.0,
        count = unwrapped.size,
    )
}

data class DateStats(val dates: List<LocalDate>, val averageGap: Double?, val last: LocalDate?)

/** Las fechas distintas apuntadas, en orden, y cada cuántos días caen. */
fun dateStats(answers: List<StatsAnswer>): DateStats {
    val dates = answers.mapNotNull { parseDateAnswer(it.value) }.distinct().sorted()
    val gaps = dates.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toDouble() }
    return DateStats(dates, gaps.takeIf { it.isNotEmpty() }?.average(), dates.lastOrNull())
}

fun shortDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMM", es)).trimEnd('.')

/** Como NumbersCalendar, pero con el texto que se quiera en cada celda (una hora, una fecha). */
@Composable
fun TextCalendar(
    daysInMonth: Int,
    firstWeekdayOffset: Int,
    textByDate: Map<String, String>,
    monthKey: String,
    modifier: Modifier = Modifier,
    onDayClick: ((Int) -> Unit)? = null,
) {
    DayColorCalendar(daysInMonth, firstWeekdayOffset, modifier, null, onDayClick) { day, cellPx, textMeasurer ->
        val text = textByDate["$monthKey-${day.toString().padStart(2, '0')}"]
        drawRect(if (text == null) CheckinSurface else CheckinSurfaceElevated, size = androidx.compose.ui.geometry.Size(cellPx, cellPx))
        val pad = 3.dp.toPx()
        drawText(textMeasurer, day.toString(), topLeft = Offset(pad, pad), style = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = CheckinTextMuted))
        if (text != null) {
            val style = CheckinType.mono.copy(fontSize = 11.sp, color = CheckinText)
            val measured = textMeasurer.measure(text, style)
            drawText(textMeasurer, text, topLeft = Offset((cellPx - measured.size.width) / 2f, (cellPx - measured.size.height) / 2f + pad), style = style)
        }
    }
}

/**
 * Hora de cada día del mes: el eje Y es un reloj con lo más temprano arriba
 * (como una agenda), una franja entre la hora más temprana y la más tarde y
 * una línea discontinua en la media.
 */
@Composable
fun TimeOfDayChart(stats: TimeStats, daysInMonth: Int, height: Dp, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val pad = maxOf(30.0, (stats.latest - stats.earliest) * 0.15)
    // Las marcas del eje caen en horas en punto.
    val top = Math.floor((stats.earliest - pad) / 60) * 60
    val bottom = Math.ceil((stats.latest + pad) / 60) * 60
    val range = (bottom - top).coerceAtLeast(60.0)
    val stepHours = when {
        range <= 4 * 60 -> 1
        range <= 8 * 60 -> 2
        range <= 14 * 60 -> 3
        else -> 6
    }
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val yAxisWidth = 40.dp.toPx()
        val paddingTop = 8.dp.toPx()
        val xLabelsHeight = 18.dp.toPx()
        val plotWidth = size.width - yAxisWidth - 8.dp.toPx()
        val plotBottom = size.height - xLabelsHeight
        val plotHeight = plotBottom - paddingTop
        fun yFor(v: Double) = (paddingTop + (v - top) / range * plotHeight).toFloat()
        fun xFor(day: Int) = yAxisWidth + (day - 0.5f) / daysInMonth * plotWidth
        val labelStyle = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = CheckinTextMuted)

        var tick = top
        while (tick <= bottom + 0.1) {
            val y = yFor(tick)
            drawLine(CheckinBorder.copy(alpha = 0.5f), Offset(yAxisWidth, y), Offset(size.width, y), strokeWidth = 1f)
            val label = textMeasurer.measure(fmtClock(tick), labelStyle)
            drawText(label, topLeft = Offset(yAxisWidth - label.size.width - 6.dp.toPx(), y - label.size.height / 2f))
            tick += stepHours * 60
        }
        listOf(1, 10, 20, daysInMonth).distinct().forEach { day ->
            val label = textMeasurer.measure(day.toString(), labelStyle)
            drawText(label, topLeft = Offset(xFor(day) - label.size.width / 2f, plotBottom + 3.dp.toPx()))
        }
        if (stats.points.isEmpty()) return@Canvas

        drawRect(
            CheckinSurfaceElevated,
            topLeft = Offset(yAxisWidth, yFor(stats.earliest)),
            size = androidx.compose.ui.geometry.Size(plotWidth, (yFor(stats.latest) - yFor(stats.earliest)).coerceAtLeast(1f)),
        )
        val avgY = yFor(stats.average)
        drawLine(CheckinTextMuted, Offset(yAxisWidth, avgY), Offset(yAxisWidth + plotWidth, avgY), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))

        val path = androidx.compose.ui.graphics.Path()
        stats.points.forEachIndexed { i, (day, v) -> if (i == 0) path.moveTo(xFor(day), yFor(v)) else path.lineTo(xFor(day), yFor(v)) }
        drawPath(path, CheckinAccent.copy(alpha = 0.35f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))
        stats.points.forEach { (day, v) -> drawCircle(CheckinAccent, radius = 3.5.dp.toPx(), center = Offset(xFor(day), yFor(v))) }
    }
}

/**
 * Las fechas apuntadas sobre una línea de tiempo, de la primera a hoy, con los
 * días que pasan entre una y la siguiente encima de cada tramo.
 */
@Composable
fun DateTimelineChart(stats: DateStats, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val today = LocalDate.now()
    val dates = stats.dates
    Canvas(modifier = modifier.fillMaxWidth().height(96.dp)) {
        if (dates.isEmpty()) return@Canvas
        val start = dates.first().minusDays(2)
        val end = maxOf(today, dates.last()).plusDays(2)
        val totalDays = ChronoUnit.DAYS.between(start, end).coerceAtLeast(1).toFloat()
        val side = 12.dp.toPx()
        val lineY = size.height * 0.55f
        fun xFor(d: LocalDate) = side + ChronoUnit.DAYS.between(start, d) / totalDays * (size.width - 2 * side)
        val small = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = CheckinTextMuted)

        drawLine(CheckinBorder, Offset(side, lineY), Offset(size.width - side, lineY), strokeWidth = 2.dp.toPx())

        // Una marca por mes, con su nombre debajo si cabe.
        var month = start.withDayOfMonth(1).plusMonths(1)
        var lastLabelRight = -1f
        while (!month.isAfter(end)) {
            val x = xFor(month)
            drawLine(CheckinBorder, Offset(x, lineY - 4.dp.toPx()), Offset(x, lineY + 4.dp.toPx()), strokeWidth = 1f)
            val label = textMeasurer.measure(month.format(DateTimeFormatter.ofPattern("MMM", es)).trimEnd('.'), small)
            if (x > lastLabelRight + 4.dp.toPx()) {
                drawText(label, topLeft = Offset(x - label.size.width / 2f, lineY + 8.dp.toPx()))
                lastLabelRight = x + label.size.width / 2f
            }
            month = month.plusMonths(1)
        }

        // Días entre fechas seguidas, si el tramo es lo bastante ancho para el número.
        dates.zipWithNext().forEach { (a, b) ->
            val label = textMeasurer.measure("${ChronoUnit.DAYS.between(a, b)} d", small)
            val x0 = xFor(a)
            val x1 = xFor(b)
            if (x1 - x0 > label.size.width + 8.dp.toPx()) {
                drawText(label, topLeft = Offset((x0 + x1 - label.size.width) / 2f, lineY - label.size.height - 8.dp.toPx()))
            }
        }

        val todayX = xFor(today)
        drawLine(CheckinTextMuted, Offset(todayX, lineY - 10.dp.toPx()), Offset(todayX, lineY + 10.dp.toPx()), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
        val hoy = textMeasurer.measure("hoy", small)
        drawText(hoy, topLeft = Offset((todayX - hoy.size.width / 2f).coerceIn(0f, size.width - hoy.size.width), lineY - hoy.size.height - 24.dp.toPx()))

        dates.forEach { d -> drawCircle(CheckinAccent, radius = 5.dp.toPx(), center = Offset(xFor(d), lineY)) }
    }
}
