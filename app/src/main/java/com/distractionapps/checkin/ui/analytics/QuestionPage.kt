package com.distractionapps.checkin.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.data.db.entity.CheckinPresetEntity
import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity
import com.distractionapps.checkin.domain.checkins.NumericKind
import com.distractionapps.checkin.domain.time.daysInMonth
import com.distractionapps.checkin.domain.time.firstWeekdayOffsetMondayFirst
import com.distractionapps.checkin.ui.common.ScaleLegend
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec (CheckinStatsView.tsx#QuestionPage): calendario del mes + "evolución"/"reparto" + "desde {fecha}". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionPage(
    question: CheckinQuestionEntity,
    monthKey: String,
    monthAnswers: List<StatsAnswer>,
    allAnswers: List<StatsAnswer>,
    presets: List<CheckinPresetEntity>,
    onPressDay: (String) -> Unit,
) {
    val daysInMonth = remember(monthKey) { daysInMonth(monthKey) }
    val offset = remember(monthKey) { firstWeekdayOffsetMondayFirst(monthKey) }
    val monthSeries = remember(monthAnswers) { seriesForQuestion(monthAnswers) }
    val allRaw = remember(allAnswers) { rawSeriesForQuestion(allAnswers) }
    val firstAnsweredAt = allRaw.lastOrNull()?.answeredAt
    val sinceLabel = if (firstAnsweredAt != null) "desde ${firstAnsweredAt.take(10)}" else "sin registros todavía"

    val kind = NumericKind.of(question)
    // Los mismos colores en el calendario y en el donut: las opciones sin color propio lo toman de AutoLabelColors.
    val labelPresets = remember(presets) {
        presets.map { p -> LabelPreset(p.label, p.color?.let { runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(it)) }.getOrNull() }) }
    }
    val labelColors = remember(monthSeries, labelPresets) { labelsStats(monthSeries, labelPresets).legend.associate { it.first to it.third } }

    fun dayKey(day: Int) = "$monthKey-${day.toString().padStart(2, '0')}"

    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = CheckinSpacing.xl)) {
        when (question.scaleType) {
            "numeric" -> when (kind) {
                NumericKind.TIME -> {
                    val stats = remember(monthAnswers) { timeStats(monthAnswers) }
                    TextCalendar(daysInMonth, offset, stats.perDay, monthKey, onDayClick = { onPressDay(dayKey(it)) })
                    Text(
                        if (stats.count == 0) "Sin registros este mes"
                        else "media ${fmtClock(stats.average)} · más pronto ${fmtClock(stats.earliest)} · más tarde ${fmtClock(stats.latest)}",
                        style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted),
                        modifier = Modifier.padding(top = CheckinSpacing.sm),
                    )
                }
                NumericKind.DATE -> {
                    val perDay = remember(monthAnswers) {
                        monthAnswers.groupBy { it.answeredAt.take(10) }
                            .mapNotNull { (day, list) -> list.mapNotNull { parseDateAnswer(it.value) }.lastOrNull()?.let { d -> day to "${d.dayOfMonth}/${d.monthValue}" } }
                            .toMap()
                    }
                    TextCalendar(daysInMonth, offset, perDay, monthKey, onDayClick = { onPressDay(dayKey(it)) })
                }
                NumericKind.NUMBER -> {
                val perDay = monthAnswers.groupBy { it.answeredAt.take(10) }
                    .mapValues { (_, list) -> list.mapNotNull { parseNumericAnswer(it.value).takeIf { v -> !v.isNaN() } }.average() }
                NumbersCalendar(daysInMonth, offset, perDay, monthKey, onDayClick = { onPressDay(dayKey(it)) })
                val stats = remember(monthAnswers) { numericStats(monthAnswers) }
                Text(
                    "media ${fmtNumber(stats.average)} · mín ${fmtNumber(stats.min)} · máx ${fmtNumber(stats.max)} · ${stats.count} registros",
                    style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted),
                    modifier = Modifier.padding(top = CheckinSpacing.sm),
                )
                }
            }
            "scale" -> {
                val steps = question.scaleSteps ?: 5
                val cells = remember(monthSeries, steps) { scaleStats(monthSeries, steps) }
                StatsCalendar(daysInMonth, offset, cells, monthKey, onDayClick = { onPressDay(dayKey(it)) })
                val stepLabels = (1..steps).map { step -> presets.find { it.value == step.toString() }?.label }
                ScaleLegend(
                    steps = steps,
                    minLabel = question.scaleMinLabel ?: "",
                    maxLabel = question.scaleMaxLabel ?: "",
                    stepLabels = stepLabels,
                    modifier = Modifier.padding(top = CheckinSpacing.sm, bottom = CheckinSpacing.sm),
                )
            }
            else -> {
                val result = remember(monthSeries, labelPresets) { labelsStats(monthSeries, labelPresets) }
                LabelsCalendar(daysInMonth, offset, result.badgesByDate, monthKey, onDayClick = { onPressDay(dayKey(it)) })
                Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm, bottom = CheckinSpacing.lg)) {
                    FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(CheckinSpacing.md)) {
                        if (result.legend.isEmpty()) {
                            Text("Sin registros este mes", style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted))
                        }
                        result.legend.forEach { (label, count, color) ->
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier.size(10.dp).background(color, androidx.compose.foundation.shape.RoundedCornerShape(5.dp)),
                                )
                                Text("$label · $count", style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted))
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(CheckinSpacing.lg))
        Text(
            when {
                question.scaleType != "numeric" -> "Reparto de respuestas"
                kind == NumericKind.TIME -> "Hora de cada día"
                kind == NumericKind.DATE -> "Fechas apuntadas"
                else -> "Evolución del mes"
            },
            style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted),
            modifier = Modifier.padding(bottom = CheckinSpacing.sm),
        )
        if (allRaw.isEmpty()) {
            Text("Sin registros todavía.", style = CheckinType.body.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted))
        } else if (kind == NumericKind.TIME) {
            val stats = remember(monthAnswers) { timeStats(monthAnswers) }
            TimeOfDayChart(stats, daysInMonth, height = 220.dp)
            Text(sinceLabel, style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted))
        } else if (kind == NumericKind.DATE) {
            val stats = remember(allAnswers) { dateStats(allAnswers) }
            DateTimelineChart(stats)
            val last = stats.last
            val parts = buildList {
                if (last != null) {
                    val ago = java.time.temporal.ChronoUnit.DAYS.between(last, java.time.LocalDate.now())
                    add("última ${shortDate(last)}" + when {
                        ago == 0L -> " (hoy)"
                        ago > 0 -> " (hace $ago d)"
                        else -> " (dentro de ${-ago} d)"
                    })
                }
                stats.averageGap?.let { add("cada ~${Math.round(it)} días") }
                add("${stats.dates.size} fechas")
            }
            Text(parts.joinToString(" · "), style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.sm))
            Text(sinceLabel, style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted))
        } else if (question.scaleType == "numeric") {
            val monthLine = remember(monthAnswers) { numericStats(monthAnswers) }
            val muted = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted)
            Text("↑ ${question.shortLabel?.takeIf { it.isNotBlank() } ?: question.label}", style = muted, maxLines = 1)
            if (monthLine.chartPoints.isEmpty()) {
                Text("Sin registros este mes.", style = CheckinType.body.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted), modifier = Modifier.padding(vertical = CheckinSpacing.md))
            } else {
                LineTrendChart(monthLine.chartPoints, daysInMonth, height = 220.dp, modifier = Modifier.padding(top = CheckinSpacing.xs))
                Text("día del mes →", style = muted, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                Text(numericChangeSummary(monthLine, monthKey, allAnswers), style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinText), modifier = Modifier.padding(top = CheckinSpacing.sm))
            }
            Text(sinceLabel, style = muted, modifier = Modifier.padding(top = CheckinSpacing.xs))
        } else {
            val distribution = remember(allAnswers, presets, labelColors) { buildDistribution(question, allAnswers, presets, labelColors) }
            DonutChart(distribution)
            Text(sinceLabel, style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.sm))
        }
    }
}

private fun buildDistribution(question: CheckinQuestionEntity, allAnswers: List<StatsAnswer>, presets: List<CheckinPresetEntity>, labelColors: Map<String, androidx.compose.ui.graphics.Color>): List<DonutSlice> {
    val counts = allAnswers.groupingBy { it.value }.eachCount()
    if (question.scaleType == "scale") {
        val steps = question.scaleSteps ?: 5
        return (1..steps).map { step ->
            val value = step.toString()
            val label = presets.find { it.value == value }?.label ?: "$value/$steps"
            DonutSlice(label, counts[value] ?: 0, grayscaleForStep(step.toDouble(), steps))
        }
    }
    val known = presets.map { p ->
        val color = p.color?.let { runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
            ?: labelColors[p.label] ?: com.distractionapps.checkin.ui.theme.CheckinTextMuted
        DonutSlice(p.label, counts[p.value] ?: 0, color)
    }
    val extras = counts.filterKeys { value -> presets.none { it.value == value } }
        .map { (value, count) -> DonutSlice(value, count, labelColors[value] ?: com.distractionapps.checkin.ui.theme.CheckinTextMuted) }
    return (known + extras).filter { it.value > 0 }
}

/**
 * Qué ha cambiado: del primer al último registro del mes, y la media frente a
 * la del mes anterior si lo hubo.
 */
private fun numericChangeSummary(month: NumericResult, monthKey: String, allAnswers: List<StatsAnswer>): String {
    fun signed(d: Double) = (if (d > 0) "+" else if (d < 0) "−" else "±") + fmtNumber(kotlin.math.abs(d))
    val parts = mutableListOf<String>()
    val first = month.chartPoints.first()
    val last = month.chartPoints.last()
    if (month.chartPoints.size > 1) {
        parts += "del día ${first.day} al ${last.day}: ${fmtNumber(first.value)} → ${fmtNumber(last.value)} (${signed(last.value - first.value)})"
    }
    val prev = runCatching { java.time.YearMonth.parse(monthKey).minusMonths(1) }.getOrNull()
    if (prev != null) {
        val prevValues = allAnswers.filter { it.answeredAt.startsWith(prev.toString()) }
            .map { parseNumericAnswer(it.value) }.filter { !it.isNaN() }
        if (prevValues.isNotEmpty()) {
            val name = prev.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.forLanguageTag("es")).trimEnd('.')
            parts += "media ${signed(month.average - prevValues.average())} vs. $name"
        }
    }
    return parts.joinToString(" · ").ifEmpty { "Un solo registro este mes." }
}
