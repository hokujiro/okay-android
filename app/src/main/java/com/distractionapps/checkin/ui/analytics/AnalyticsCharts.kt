package com.distractionapps.checkin.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.ui.common.DayColorCalendar
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import kotlin.math.cos
import kotlin.math.sin

/** Spec (StatsCalendar.tsx): grid de una pregunta `scale`, color continuo + punto si hay >1 respuesta. */
@Composable
fun StatsCalendar(
    daysInMonth: Int,
    firstWeekdayOffset: Int,
    cellsByDate: Map<String, ScaleCell>,
    monthKey: String,
    modifier: Modifier = Modifier,
    selectedDay: Int? = null,
    onDayClick: ((Int) -> Unit)? = null,
) {
    DayColorCalendar(daysInMonth, firstWeekdayOffset, modifier, selectedDay, onDayClick) { day, cellPx, textMeasurer ->
        val key = "$monthKey-${day.toString().padStart(2, '0')}"
        val cell = cellsByDate[key]
        val bg = cell?.bg ?: CheckinSurface
        val fg = cell?.fg ?: CheckinTextMuted
        drawRect(bg, size = androidx.compose.ui.geometry.Size(cellPx, cellPx))
        val pad = 3.dp.toPx()
        drawText(textMeasurer, day.toString(), topLeft = Offset(pad, pad), style = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = fg))
        if (cell != null && cell.count > 1) {
            val dotR = 2.5.dp.toPx()
            drawCircle(cell.fg, radius = dotR, center = Offset(cellPx - pad - dotR, pad + dotR))
        }
    }
}

/** Spec (LabelsCalendar.tsx): hasta 4 respuestas = franjas horizontales; más de 4 = puntos. */
@Composable
fun LabelsCalendar(
    daysInMonth: Int,
    firstWeekdayOffset: Int,
    badgesByDate: Map<String, List<LabelBadge>>,
    monthKey: String,
    modifier: Modifier = Modifier,
    selectedDay: Int? = null,
    onDayClick: ((Int) -> Unit)? = null,
) {
    DayColorCalendar(daysInMonth, firstWeekdayOffset, modifier, selectedDay, onDayClick) { day, cellPx, textMeasurer ->
        val key = "$monthKey-${day.toString().padStart(2, '0')}"
        val badges = badgesByDate[key].orEmpty()
        val asStripes = badges.isNotEmpty() && badges.size <= 4
        val asDots = badges.size > 4
        val numberColor = if (asStripes) fgFor(badges.first().bg) else CheckinTextMuted
        drawRect(CheckinSurface, size = androidx.compose.ui.geometry.Size(cellPx, cellPx))
        if (asStripes) {
            val stripeH = cellPx / badges.size
            badges.forEachIndexed { i, badge ->
                drawRect(badge.bg, topLeft = Offset(0f, i * stripeH), size = androidx.compose.ui.geometry.Size(cellPx, stripeH))
            }
        }
        val pad = 3.dp.toPx()
        drawText(textMeasurer, day.toString(), topLeft = Offset(pad, pad), style = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = numberColor))
        if (asDots) {
            val dotSize = 6.dp.toPx()
            val dotGap = 1.dp.toPx()
            val shown = badges.take(6)
            val totalW = shown.size * dotSize + (shown.size - 1).coerceAtLeast(0) * dotGap
            var x = (cellPx - totalW) / 2f
            val y = cellPx - 2.dp.toPx() - dotSize
            shown.forEach { badge ->
                drawCircle(badge.bg, radius = dotSize / 2, center = Offset(x + dotSize / 2, y + dotSize / 2))
                x += dotSize + dotGap
            }
        }
    }
}

/** Spec (NumbersCalendar.tsx): el número del día (promedio si hubo varias respuestas) sobre la celda. */
@Composable
fun NumbersCalendar(
    daysInMonth: Int,
    firstWeekdayOffset: Int,
    valueByDate: Map<String, Double>,
    monthKey: String,
    modifier: Modifier = Modifier,
    selectedDay: Int? = null,
    onDayClick: ((Int) -> Unit)? = null,
) {
    DayColorCalendar(daysInMonth, firstWeekdayOffset, modifier, selectedDay, onDayClick) { day, cellPx, textMeasurer ->
        val key = "$monthKey-${day.toString().padStart(2, '0')}"
        val value = valueByDate[key]
        val bg = if (value == null) CheckinSurface else com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
        drawRect(bg, size = androidx.compose.ui.geometry.Size(cellPx, cellPx))
        val pad = 3.dp.toPx()
        drawText(textMeasurer, day.toString(), topLeft = Offset(pad, pad), style = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = CheckinTextMuted))
        if (value != null) {
            val text = fmtNumber(value)
            val style = CheckinType.mono.copy(fontSize = 13.sp, color = CheckinText)
            val measured = textMeasurer.measure(text, style)
            val topLeft = Offset((cellPx - measured.size.width) / 2f, (cellPx - measured.size.height) / 2f)
            drawText(textMeasurer, text, topLeft = topLeft, style = style)
        }
    }
}

data class DonutSlice(val label: String, val value: Int, val color: Color)

/** Spec (DonutChart.tsx): anillo de reparto + leyenda con % y conteo. */
@Composable
fun DonutChart(slices: List<DonutSlice>, modifier: Modifier = Modifier) {
    val total = slices.sumOf { it.value }
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xl)) {
        Box(modifier = Modifier.size(140.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 20.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
                drawArc(
                    color = CheckinSurface,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = androidx.compose.ui.geometry.Size(diameter, diameter),
                    style = Stroke(width = strokeWidth),
                )
                var start = -90f
                if (total > 0) {
                    for (slice in slices) {
                        if (slice.value <= 0) continue
                        val sweep = slice.value.toFloat() / total * 360f
                        drawArc(
                            color = slice.color,
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = androidx.compose.ui.geometry.Size(diameter, diameter),
                            style = Stroke(width = strokeWidth),
                        )
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(total.toString(), style = CheckinType.monoLarge.copy(fontSize = 20.sp))
                Text("respuestas", style = CheckinType.caption.copy(fontSize = 10.sp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.forEach { slice ->
                val share = if (total > 0) (slice.value * 100 / total) else 0
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    Box(modifier = Modifier.size(10.dp).background(slice.color, androidx.compose.foundation.shape.RoundedCornerShape(3.dp)))
                    Text(slice.label, style = CheckinType.caption.copy(fontSize = 13.sp), maxLines = 1)
                    Text("$share% · ${slice.value}", style = CheckinType.caption.copy(color = CheckinTextMuted))
                }
            }
        }
    }
}

/**
 * Spec (LineTrendChart.tsx): cada respuesta del mes sobre su día. Lleva rejilla
 * con los valores del eje Y, los días en el X, la media en discontinua y el
 * número encima de cada punto (solo el mínimo y el máximo si hay muchos).
 */
@Composable
fun LineTrendChart(points: List<ChartPoint>, daysInMonth: Int, height: Dp, modifier: Modifier = Modifier) {
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val values = points.map { it.value }
    val dataMin = values.minOrNull() ?: 0.0
    val dataMax = values.maxOrNull() ?: 10.0
    val ticks = niceTicks(dataMin, dataMax)
    val min = ticks.first()
    val max = ticks.last()
    val range = (max - min).let { if (it <= 0.0) 1.0 else it }
    val average = if (values.isEmpty()) null else values.average()
    val minIndex = values.indexOf(dataMin)
    val maxIndex = values.indexOf(dataMax)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            val small = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = CheckinTextMuted)
            val yAxisWidth = (ticks.maxOf { textMeasurer.measure(fmtNumber(it), small).size.width } + 8.dp.toPx())
            val paddingTop = 18.dp.toPx()
            val xLabelsHeight = 18.dp.toPx()
            val plotWidth = size.width - yAxisWidth - 12.dp.toPx()
            val plotBottom = size.height - xLabelsHeight
            val plotHeight = plotBottom - paddingTop

            fun xFor(p: ChartPoint) = yAxisWidth + ((p.day - 1 + p.timeFraction) / daysInMonth) * plotWidth
            fun yFor(v: Double) = (paddingTop + (1 - (v - min) / range) * plotHeight).toFloat()

            ticks.forEach { t ->
                val y = yFor(t)
                drawLine(CheckinBorder.copy(alpha = 0.5f), Offset(yAxisWidth, y), Offset(yAxisWidth + plotWidth, y), strokeWidth = 1f)
                val label = textMeasurer.measure(fmtNumber(t), small)
                drawText(label, topLeft = Offset(yAxisWidth - label.size.width - 6.dp.toPx(), y - label.size.height / 2f))
            }
            drawLine(CheckinBorder, Offset(yAxisWidth, plotBottom), Offset(yAxisWidth + plotWidth, plotBottom), strokeWidth = 1f)
            listOf(1, 5, 10, 15, 20, 25, daysInMonth).distinct().filter { it == daysInMonth || daysInMonth - it >= 3 }.forEach { day ->
                val x = yAxisWidth + ((day - 0.5f) / daysInMonth) * plotWidth
                drawLine(CheckinBorder, Offset(x, plotBottom), Offset(x, plotBottom + 3.dp.toPx()), strokeWidth = 1f)
                val label = textMeasurer.measure(day.toString(), small)
                drawText(label, topLeft = Offset(x - label.size.width / 2f, plotBottom + 4.dp.toPx()))
            }

            if (points.isEmpty()) return@Canvas
            if (average != null) {
                val y = yFor(average)
                drawLine(CheckinTextMuted, Offset(yAxisWidth, y), Offset(yAxisWidth + plotWidth, y), strokeWidth = 1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            }
            val path = androidx.compose.ui.graphics.Path()
            points.forEachIndexed { i, p ->
                val x = xFor(p)
                val y = yFor(p.value)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = CheckinAccent, style = Stroke(width = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            val labelAll = points.size <= 12
            val valueStyle = CheckinType.mono.copy(fontSize = 10.sp, color = CheckinText)
            points.forEachIndexed { i, p ->
                val center = Offset(xFor(p), yFor(p.value))
                drawCircle(CheckinAccent, radius = 3.dp.toPx(), center = center)
                if (labelAll || i == minIndex || i == maxIndex) {
                    val label = textMeasurer.measure(fmtNumber(p.value), valueStyle)
                    val below = !labelAll && i == minIndex && minIndex != maxIndex
                    val y = if (below) center.y + 5.dp.toPx() else center.y - label.size.height - 4.dp.toPx()
                    val x = (center.x - label.size.width / 2f).coerceIn(yAxisWidth, size.width - label.size.width)
                    drawText(label, topLeft = Offset(x, y.coerceIn(0f, plotBottom - label.size.height)))
                }
            }
        }
        // La media va en una leyenda aparte: escrita dentro de la gráfica se pisaba con los puntos.
        if (average != null) {
            Row(
                modifier = Modifier.padding(top = CheckinSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Canvas(modifier = Modifier.width(18.dp).height(8.dp)) {
                    drawLine(CheckinTextMuted, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                }
                Text("media ${fmtNumber(average)}", style = CheckinType.caption.copy(color = CheckinTextMuted))
            }
        }
    }
}

/** Entre 3 y 6 marcas redondas (1, 2, 5 × 10ⁿ) que cubren [lo, hi]. */
fun niceTicks(lo: Double, hi: Double): List<Double> {
    val span = (hi - lo).let { if (it <= 0.0) maxOf(kotlin.math.abs(hi) * 0.2, 1.0) else it }
    val raw = span / 4
    val mag = Math.pow(10.0, Math.floor(Math.log10(raw)))
    val step = listOf(1.0, 2.0, 5.0, 10.0).map { it * mag }.first { it >= raw }
    var start = Math.floor(lo / step) * step
    var end = Math.ceil(hi / step) * step
    if (start == end) { start -= step; end += step }
    if (lo >= 0 && start < 0) start = 0.0
    val out = mutableListOf<Double>()
    var t = start
    while (t <= end + step / 1000) { out += Math.round(t / step * 1000) / 1000.0 * step; t += step }
    return out
}
