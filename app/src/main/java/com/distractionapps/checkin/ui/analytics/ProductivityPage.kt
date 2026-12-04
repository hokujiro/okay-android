package com.distractionapps.checkin.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.ProductivityEntryEntity
import com.distractionapps.checkin.data.db.entity.ProductivityMetricEntity
import com.distractionapps.checkin.data.repository.RoutineRepository
import com.distractionapps.checkin.domain.productivity.isProductiveEntry
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.domain.time.daysInMonth
import com.distractionapps.checkin.domain.time.firstWeekdayOffsetMondayFirst
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.HeatmapCalendar
import com.distractionapps.checkin.ui.common.HeatmapLevelColors
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

private const val AllFilter = "__all__"

/** La clave con la que se agrupa una tarea sin proyecto. */
private const val LooseProject = "__loose__"

private val Groups = listOf("metric:" to "Medidas", "routine:" to "Rutinas", "project:" to "Proyectos")

private val MetricIcons = mapOf("scale" to "sliders", "labels" to "tag", "numeric" to "hash")

/** Una tarea de proyecto terminada o con fecha este mes (spec: DoneTodoRow). */
data class ProductivityTodo(
    val title: String,
    val completedAt: String?,
    val dueDate: String?,
    val projectId: String?,
    val projectName: String,
    val projectIcon: String,
)

/**
 * Spec (DayResult en ProductivityStatsView.tsx). `counts = false` es lo que se lista pero no
 * pesa en el porcentaje (una tarea terminada un día que no tocaba); `detail` son títulos
 * sueltos, que solo se enseñan con un día o un filtro elegido, y `summaryOnly` el "+N" que
 * los sustituye cuando no.
 */
private data class DayResult(
    val key: String,
    val name: String,
    val met: Boolean,
    val value: String? = null,
    val level: Int? = null,
    val ratio: Double? = null,
    val counts: Boolean = true,
    val detail: Boolean = false,
    val summaryOnly: Boolean = false,
    val icon: String? = null,
)

private data class FilterItem(val key: String, val name: String, val icon: String)

/** Spec (stats.ts levelFromRatio): la misma escala de 0..3 grises del calendario. */
private fun levelFromRatio(ratio: Double): Int = when {
    ratio >= 1 -> 3
    ratio >= 0.66 -> 2
    ratio > 0 -> 1
    else -> 0
}

private fun iconOr(raw: String?, fallback: String) = raw?.takeIf { it.isNotBlank() } ?: fallback

/**
 * Spec (ProductivityStatsView.tsx): la productividad de cada día leída de las medidas, las
 * rutinas y las tareas de proyectos con fecha. Calendario de calor, filtros por cosa y el
 * histórico del mes (o del día elegido) agrupado en Medidas / Rutinas / Proyectos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductivityPage(
    monthKey: String,
    metrics: List<ProductivityMetricEntity>,
    entriesByMetric: Map<String, List<ProductivityEntryEntity>>,
    routineLogs: List<RoutineRepository.MonthRoutineLog>,
    todos: List<ProductivityTodo>,
) {
    val todayKey = remember { dateKey() }
    var filter by remember { mutableStateOf(AllFilter) }
    // El mes en curso empieza en hoy, que es el día que se viene a mirar; los demás, en el mes entero.
    var selectedDay by remember(monthKey) {
        mutableStateOf(if (todayKey.take(7) == monthKey) todayKey.takeLast(2).toInt() else null)
    }

    val (byDate, items) = remember(metrics, entriesByMetric, routineLogs, todos) {
        val results = mutableMapOf<String, MutableList<DayResult>>()
        val seen = linkedMapOf<String, FilterItem>()
        fun add(date: String, result: DayResult) = results.getOrPut(date) { mutableListOf() }.add(result)

        for (metric in metrics) {
            val key = "metric:${metric.id}"
            for (entry in entriesByMetric[metric.id].orEmpty()) {
                seen[key] = FilterItem(key, metric.name, MetricIcons[metric.metricType] ?: "sliders")
                add(
                    entry.date,
                    DayResult(
                        key, metric.name,
                        met = isProductiveEntry(metric.metricType, metric.comparator, metric.targetValue, entry.value),
                        value = describeValue(metric, entry.value),
                        level = gradeForEntry(metric, entry.value),
                    ),
                )
            }
        }

        for (log in routineLogs) {
            if (log.status == "skipped") continue
            val key = "routine:${log.routineId}"
            seen[key] = FilterItem(key, log.routineName, iconOr(log.routineIcon, "check-square"))
            val ratio = if (log.total > 0) log.checked.toDouble() / log.total else if (log.status == "complete") 1.0 else 0.0
            add(
                log.date,
                DayResult(
                    key, log.routineName,
                    met = ratio >= 1,
                    value = if (ratio >= 1) null else if (log.total > 0) "${log.checked}/${log.total}" else "a medias",
                    level = (ratio * 3).roundToInt(),
                    ratio = ratio,
                ),
            )
        }

        // Un día de proyecto se mide contra lo que vencía ese día y nada más: terminar algo que no
        // tocaba es trabajo igual, así que se lista, pero no es fracción de nada.
        class ProjectDay(val projectId: String, val name: String, val icon: String) {
            val done = mutableListOf<String>()
            var due = 0
            val extra = mutableListOf<String>()
        }
        val projectDays = linkedMapOf<Pair<String, String>, ProjectDay>()
        fun bucket(todo: ProductivityTodo, date: String): ProjectDay {
            val id = todo.projectId ?: LooseProject
            return projectDays.getOrPut(id to date) {
                ProjectDay(id, todo.projectName.ifBlank { "Sin proyecto" }, iconOr(todo.projectIcon, "folder"))
            }
        }
        for (todo in todos) {
            val completedOn = todo.completedAt?.take(10)
            if (todo.dueDate != null) {
                val day = bucket(todo, todo.dueDate)
                day.due += 1
                // Hecha a tiempo. Terminarla tarde cuenta el día que se terminó, sin reescribir el que se falló.
                if (completedOn != null && completedOn <= todo.dueDate) day.done += todo.title
            }
            if (completedOn != null && completedOn != todo.dueDate) bucket(todo, completedOn).extra += todo.title
        }
        for ((id, entry) in projectDays) {
            val date = id.second
            val key = "project:${entry.projectId}"
            seen[key] = FilterItem(key, entry.name, entry.icon)
            if (entry.due > 0) {
                val ratio = entry.done.size.toDouble() / entry.due
                add(date, DayResult(key, entry.name, ratio >= 1, "${entry.done.size}/${entry.due}", (ratio * 3).roundToInt(), ratio, icon = entry.icon))
            }
            entry.done.forEach { add(date, DayResult(key, it, met = true, counts = false, detail = true, icon = entry.icon)) }
            entry.extra.forEach { add(date, DayResult(key, "+ $it", met = true, counts = false, detail = true, icon = entry.icon)) }
            if (entry.extra.isNotEmpty()) {
                add(date, DayResult(key, entry.name, met = true, value = "+${entry.extra.size}", counts = false, summaryOnly = true, icon = entry.icon))
            }
        }

        // Medidas primero, luego rutinas y proyectos, cada grupo por nombre.
        fun rank(key: String) = when {
            key.startsWith("metric:") -> 0
            key.startsWith("routine:") -> 1
            else -> 2
        }
        val ordered = seen.values.sortedWith(compareBy<FilterItem> { rank(it.key) }.thenBy { it.name.lowercase() })
        results to ordered
    }

    // El calendario mide siempre la productividad del día. Sin filtro, cuánto de lo que había se
    // cumplió; con una cosa elegida, cómo de bien fue esa cosa ese día.
    val (levelByDate, percentByDate) = remember(byDate, filter) {
        val levels = mutableMapOf<String, Int>()
        val percents = mutableMapOf<String, String>()
        for ((date, day) in byDate) {
            // Un día que no ha llegado no puede haber ido mal.
            if (date > todayKey) continue
            val shown = if (filter == AllFilter) day else day.filter { it.key == filter }
            val relevant = shown.filter { it.counts }
            if (relevant.isEmpty()) continue
            val ratio = relevant.sumOf { it.ratio ?: it.level?.let { l -> l / 3.0 } ?: if (it.met) 1.0 else 0.0 } / relevant.size
            levels[date] = if (filter == AllFilter) levelFromRatio(ratio) else relevant.last().let { it.level ?: if (it.met) 3 else 0 }
            percents[date] = "${(ratio * 100).roundToInt()}%"
        }
        levels to percents
    }

    fun keyOfDay(day: Int) = "$monthKey-${day.toString().padStart(2, '0')}"

    if (metrics.isEmpty() && routineLogs.isEmpty() && todos.isEmpty()) {
        Text("Sin medidas, rutinas ni tareas completadas este mes.", style = CheckinType.body.copy(color = CheckinTextMuted))
        return
    }

    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = CheckinSpacing.xl)) {
        val days = remember(monthKey) { daysInMonth(monthKey) }
        val offset = remember(monthKey) { firstWeekdayOffsetMondayFirst(monthKey) }
        HeatmapCalendar(
            daysInMonth = days,
            firstWeekdayOffset = offset,
            levelForDay = { levelByDate[keyOfDay(it)] },
            captionForDay = { percentByDate[keyOfDay(it)] },
            selectedDay = selectedDay,
            onDayClick = { day -> selectedDay = if (selectedDay == day) null else day },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs), modifier = Modifier.padding(top = CheckinSpacing.sm)) {
            Text("Nada", style = CheckinType.caption.copy(color = CheckinTextMuted))
            HeatmapLevelColors.forEach { color -> Box(Modifier.size(14.dp).background(color, RoundedCornerShape(3.dp))) }
            Text("Mucho", style = CheckinType.caption.copy(color = CheckinTextMuted))
        }

        FlowRow(
            modifier = Modifier.padding(top = CheckinSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
        ) {
            (listOf(FilterItem(AllFilter, "Todo", "grid")) + items).forEach { item ->
                FilterChip(item, filter == item.key) { filter = item.key }
            }
        }

        val selectedKey = selectedDay?.let(::keyOfDay)
        Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm)) {
            Text(
                selectedKey?.let(::shortWeekdayDay) ?: "Histórico",
                style = CheckinType.caption.copy(color = CheckinTextMuted),
                modifier = Modifier.weight(1f),
            )
            if (selectedKey != null) {
                Text(
                    "Ver todo el mes",
                    style = CheckinType.caption.copy(color = CheckinAccent, fontWeight = FontWeight.Bold),
                    modifier = Modifier.clickable { selectedDay = null },
                )
            }
        }

        // Con un día o una cosa elegida se ven los títulos de lo hecho; el mes entero de todo, en cuentas.
        val detailed = filter != AllFilter || selectedKey != null
        val history = byDate.entries
            .filter { it.key <= todayKey && (selectedKey == null || it.key == selectedKey) }
            .map { it.key to (if (filter == AllFilter) it.value else it.value.filter { r -> r.key == filter }) }
            .filter { it.second.isNotEmpty() }
            .sortedByDescending { it.first }

        if (history.isEmpty()) {
            Text(if (selectedKey != null) "Nada registrado este día." else "Sin registros este mes.", style = CheckinType.body.copy(color = CheckinTextMuted))
        }
        history.forEach { (date, results) ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(CheckinBorder))
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
            ) {
                // El día con el mismo cuadrado que le dio el calendario.
                Row(modifier = Modifier.width(76.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    Box(Modifier.size(10.dp).background(HeatmapLevelColors.getOrElse(levelByDate[date] ?: 0) { CheckinSurface }, RoundedCornerShape(3.dp)))
                    Column {
                        Text(shortWeekdayDay(date), style = CheckinType.caption.copy(color = CheckinTextMuted))
                        Text(percentByDate[date].orEmpty(), style = CheckinType.mono.copy(fontSize = 12.sp, color = CheckinText))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    Groups.forEach { (prefix, label) ->
                        val inGroup = results.filter { it.key.startsWith(prefix) && if (detailed) !it.summaryOnly else !it.detail }
                        if (inGroup.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(label.uppercase(), style = CheckinType.caption.copy(fontSize = 10.sp, letterSpacing = 0.8.sp, color = CheckinTextMuted))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    inGroup.forEach { ResultChip(it) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Un resultado del día: borde izquierdo de acento si se cumplió, gris si no, tenue si no cuenta. */
@Composable
private fun ResultChip(result: DayResult) {
    Row(
        modifier = Modifier
            .alpha(if (result.counts) 1f else 0.85f)
            .background(CheckinSurface, RoundedCornerShape(6.dp))
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(if (!result.counts) CheckinBorder else if (result.met) CheckinAccent else CheckinTextMuted),
        )
        Row(
            modifier = Modifier.padding(horizontal = CheckinSpacing.sm, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            result.icon?.let { AppIcon(it, size = 11.dp, tint = CheckinTextMuted) }
            Text(
                result.name + (result.value?.let { " · $it" } ?: ""),
                style = CheckinType.caption.copy(fontSize = 13.sp, color = if (result.met) CheckinText else CheckinTextMuted),
            )
        }
    }
}

@Composable
private fun FilterChip(item: FilterItem, selected: Boolean, onClick: () -> Unit) {
    val tone = if (selected) CheckinInvertText else CheckinTextMuted
    Row(
        modifier = Modifier
            .height(30.dp)
            .background(if (selected) CheckinInvert else CheckinSurface, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = CheckinSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppIcon(item.icon, size = 12.dp, tint = tone)
        Text(item.name, maxLines = 1, style = CheckinType.caption.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tone))
    }
}

/** "2026-11-25" → "mié 25". */
private fun shortWeekdayDay(key: String): String {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key) ?: return key
    return SimpleDateFormat("EEE d", Locale.forLanguageTag("es")).format(date).replace(".", "")
}

/** Spec (describeValue): el nombre del paso (o n/pasos) en una escala; lo guardado en lo demás. */
private fun describeValue(metric: ProductivityMetricEntity, raw: String): String {
    if (metric.metricType != "scale") return raw
    val names = runCatching {
        val array = org.json.JSONArray(metric.stepLabels ?: "[]")
        (0 until array.length()).map { if (array.isNull(it)) null else array.getString(it) }
    }.getOrDefault(emptyList())
    val named = raw.toIntOrNull()?.let { names.getOrNull(it - 1) }
    return named?.takeIf { it.isNotBlank() } ?: "$raw/${metric.scaleSteps ?: names.size}"
}

/** Spec (gradeOf): una escala por lo alto que cae (al revés si menos es mejor); un número contra su objetivo. */
private fun gradeForEntry(metric: ProductivityMetricEntity, raw: String): Int? {
    val value = raw.toDoubleOrNull() ?: return null
    if (metric.metricType == "scale") {
        val steps = metric.scaleSteps ?: 2
        val position = if (steps > 1) (value - 1) / (steps - 1) else 1.0
        return levelFromRatio(if (metric.comparator == "lte") 1 - position else position)
    }
    if (metric.metricType == "numeric") {
        val target = metric.targetValue?.toDoubleOrNull() ?: return null
        if (target == 0.0) return null
        val ratio = if (metric.comparator == "lte") target / maxOf(value, 0.0001) else value / target
        return levelFromRatio(ratio.coerceAtMost(1.0))
    }
    return null
}
