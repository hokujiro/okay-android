package com.distractionapps.checkin.ui.analytics

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.distractionapps.checkin.ui.theme.AutoLabelColors
import com.distractionapps.checkin.ui.theme.CheckinOnAccent
import com.distractionapps.checkin.ui.theme.CheckinText

/** Puerto directo de `features/checkins/stats.ts` — fórmulas exactas para Análisis. */

data class StatsAnswer(val answeredAt: String, val value: String)
data class DaySeries(val date: String, val values: List<String>)

fun seriesForQuestion(answers: List<StatsAnswer>): List<DaySeries> {
    val byDate = LinkedHashMap<String, MutableList<String>>()
    for (a in answers.sortedBy { it.answeredAt }) {
        val date = a.answeredAt.take(10)
        byDate.getOrPut(date) { mutableListOf() }.add(a.value)
    }
    return byDate.map { (date, values) -> DaySeries(date, values) }
}

/** Newest-first, como `rawSeriesForQuestion`. */
fun rawSeriesForQuestion(answers: List<StatsAnswer>): List<StatsAnswer> = answers.sortedByDescending { it.answeredAt }

private val scaleDarkGray = Color(0xFF4A4A4D)

fun grayscaleForStep(step: Double, steps: Int): Color {
    if (steps <= 1) return CheckinText
    val t = ((step - 1) / (steps - 1).toDouble()).coerceIn(0.0, 1.0)
    return lerp(scaleDarkGray, CheckinText, t.toFloat())
}

fun fgFor(bg: Color): Color {
    val luminance = 0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue
    return if (luminance > 0.55f) CheckinOnAccent else CheckinText
}

data class ScaleCell(val bg: Color, val fg: Color, val count: Int)

fun scaleStats(series: List<DaySeries>, steps: Int): Map<String, ScaleCell> {
    val result = LinkedHashMap<String, ScaleCell>()
    for ((date, values) in series) {
        val step = (values.last().toDoubleOrNull() ?: 1.0).coerceIn(1.0, steps.toDouble())
        val bg = grayscaleForStep(step, steps)
        result[date] = ScaleCell(bg, fgFor(bg), values.size)
    }
    return result
}

data class LabelPreset(val label: String, val color: Color?)
data class LabelBadge(val bg: Color, val label: String)
data class LabelsResult(val badgesByDate: Map<String, List<LabelBadge>>, val legend: List<Triple<String, Int, Color>>)

fun labelsStats(series: List<DaySeries>, presets: List<LabelPreset>): LabelsResult {
    val presetByLabel = presets.associateBy { it.label }
    val colorByLabel = LinkedHashMap<String, Color>()
    var autoIndex = 0
    fun colorFor(label: String): Color {
        presetByLabel[label]?.color?.let { return it }
        return colorByLabel.getOrPut(label) { AutoLabelColors[autoIndex++ % AutoLabelColors.size] }
    }

    val badgesByDate = LinkedHashMap<String, List<LabelBadge>>()
    val dayCounts = LinkedHashMap<String, Int>()
    for ((date, values) in series) {
        badgesByDate[date] = values.map { LabelBadge(colorFor(it), it) }
        for (label in values) dayCounts[label] = (dayCounts[label] ?: 0) + 1
    }
    val extras = dayCounts.keys.filter { it !in presetByLabel }
    val legend = (presets.map { it.label } + extras).map { label -> Triple(label, dayCounts[label] ?: 0, colorFor(label)) }
    return LabelsResult(badgesByDate, legend)
}

fun parseNumericAnswer(raw: String): Double = raw.trim().replace(',', '.').toDoubleOrNull() ?: Double.NaN

data class ChartPoint(val day: Int, val timeFraction: Float, val value: Double)
data class NumericResult(val chartPoints: List<ChartPoint>, val average: Double, val min: Double, val max: Double, val sum: Double, val count: Int)

fun numericStats(points: List<StatsAnswer>): NumericResult {
    val chartPoints = points.mapNotNull { p ->
        val datePart = p.answeredAt.take(10)
        val timePart = p.answeredAt.drop(11).take(5).ifEmpty { "00:00" }
        val day = datePart.takeLast(2).toIntOrNull() ?: return@mapNotNull null
        val parts = timePart.split(":")
        val hh = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val mm = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val timeFraction = (hh * 60 + mm) / (24f * 60f)
        val value = parseNumericAnswer(p.value)
        if (value.isNaN()) null else ChartPoint(day, timeFraction, value)
    }.sortedBy { it.day + it.timeFraction }

    val values = chartPoints.map { it.value }
    return NumericResult(
        chartPoints = chartPoints,
        average = if (values.isNotEmpty()) values.average() else 0.0,
        min = values.minOrNull() ?: 0.0,
        max = values.maxOrNull() ?: 0.0,
        sum = values.sum(),
        count = values.size,
    )
}

fun fmtNumber(n: Double): String = if (n == Math.floor(n) && !n.isInfinite()) n.toInt().toString() else "%.1f".format(n)
