package com.distractionapps.checkin.domain.checkins

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.distractionapps.checkin.ui.theme.AutoLabelColors
import com.distractionapps.checkin.ui.theme.CheckinOnAccent
import com.distractionapps.checkin.ui.theme.CheckinText

/**
 * Un punto respondido de una pregunta, ya ordenado cronológicamente por el
 * caller. [value] es el texto crudo guardado en checkin_answers.value.
 * Spec §4 (checkins/stats.ts).
 */
data class AnsweredPoint(
    val dateKey: String,
    val answeredAt: String,
    val timeFraction: Float,
    val value: String,
)

data class PresetInfo(val value: String, val label: String, val color: Color?)

// --- scale ---

private val scaleDarkGray = Color(0xFF4A4A4D)

/** Interpolación lineal continua (no bucketizada) entre #4A4A4D y el texto claro. */
fun grayscaleForStep(step: Int, steps: Int): Color {
    if (steps <= 1) return scaleDarkGray
    val t = ((step - 1).toFloat() / (steps - 1).toFloat()).coerceIn(0f, 1f)
    return lerp(scaleDarkGray, CheckinText, t)
}

data class ScaleStats(val stepByDate: Map<String, Int>)

/** El valor del día es la ÚLTIMA respuesta de ese día, no un promedio. */
fun scaleStats(points: List<AnsweredPoint>): ScaleStats {
    val byDate = LinkedHashMap<String, Int>()
    for (point in points) {
        val step = point.value.toIntOrNull() ?: continue
        byDate[point.dateKey] = step
    }
    return ScaleStats(byDate)
}

// --- labels ---

data class LabelBadge(val label: String, val color: Color)
data class LabelLegendEntry(val label: String, val color: Color, val isOrphan: Boolean)
data class LabelsStats(val badgesByDate: Map<String, List<LabelBadge>>, val legend: List<LabelLegendEntry>)

/**
 * Cada respuesta del día es su propio badge (no se colapsa a "la más
 * común"). Color: el del preset si lo tiene, si no uno autociclado de
 * AUTO_LABEL_COLORS. Leyenda: todas las opciones de la pregunta en su
 * orden, más las que aparecen en respuestas pero ya no son preset
 * (renombradas/borradas), al final.
 */
fun labelsStats(points: List<AnsweredPoint>, presets: List<PresetInfo>): LabelsStats {
    val colorByValue = LinkedHashMap<String, Color>()
    presets.forEachIndexed { index, preset ->
        colorByValue[preset.value] = preset.color ?: AutoLabelColors[index % AutoLabelColors.size]
    }
    val labelByValue = presets.associate { it.value to it.label }

    val badgesByDate = LinkedHashMap<String, MutableList<LabelBadge>>()
    val orphanValues = LinkedHashSet<String>()
    var nextAutoIndex = presets.size
    for (point in points) {
        val value = point.value
        val color = colorByValue.getOrPut(value) {
            orphanValues.add(value)
            AutoLabelColors[nextAutoIndex++ % AutoLabelColors.size]
        }
        val label = labelByValue[value] ?: value
        badgesByDate.getOrPut(point.dateKey) { mutableListOf() }.add(LabelBadge(label, color))
    }

    val legend = presets.map { LabelLegendEntry(it.label, colorByValue[it.value]!!, isOrphan = false) } +
        orphanValues.map { LabelLegendEntry(labelByValue[it] ?: it, colorByValue[it]!!, isOrphan = true) }

    return LabelsStats(badgesByDate, legend)
}

// --- numeric ---

data class NumericPoint(val dateKey: String, val timeFraction: Float, val value: Double)
data class NumericStats(
    val points: List<NumericPoint>,
    val average: Double?,
    val min: Double?,
    val max: Double?,
    val sum: Double,
    val count: Int,
)

/** Teclados en español/numéricos usan coma decimal: "48,8" -> 48.8. */
fun parseNumericAnswer(raw: String): Double? = raw.trim().replace(',', '.').toDoubleOrNull()

fun numericStats(points: List<AnsweredPoint>): NumericStats {
    val parsed = points.mapNotNull { point ->
        parseNumericAnswer(point.value)?.let { NumericPoint(point.dateKey, point.timeFraction, it) }
    }
    val values = parsed.map { it.value }
    return NumericStats(
        points = parsed,
        average = if (values.isNotEmpty()) values.average() else null,
        min = values.minOrNull(),
        max = values.maxOrNull(),
        sum = values.sum(),
        count = values.size,
    )
}

/** Contraste de texto por luminancia (0.299r+0.587g+0.114b), umbral 0.55. */
fun fgFor(bg: Color): Color {
    val luminance = 0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue
    return if (luminance > 0.55f) CheckinOnAccent else CheckinText
}
