package com.distractionapps.checkin.widgets

import android.content.Context
import androidx.room.InvalidationTracker
import com.distractionapps.checkin.data.db.CheckinDatabase
import com.distractionapps.checkin.data.db.dao.AlarmsDao
import com.distractionapps.checkin.domain.alarms.getNextAlarmOccurrence
import com.distractionapps.checkin.domain.projects.parseColumns
import com.distractionapps.checkin.domain.projects.todoColumnId
import com.distractionapps.checkin.domain.routines.isDueOn
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.domain.time.nowIso
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Cuánto de cada lista viaja en la foto: lo que cabe en un widget del tamaño más grande. */
private const val WIDGET_LIST_LIMIT = 8

/**
 * Spec (widget-bridge/sync.ts + widgets/snapshot.ts): todo lo que pintan los
 * widgets, ya unido y ordenado, en un único JSON que WidgetStore guarda de
 * golpe. Se rehace cuando cambia alguna tabla que un widget muestra (y solo
 * si hay algún widget puesto), y al arrancar la app.
 */
@Singleton
class WidgetSnapshotBuilder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: CheckinDatabase,
    private val alarmsDao: AlarmsDao,
) {
    private val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Escucha las tablas de los widgets y reconstruye la foto (agrupando ráfagas de cambios). */
    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        database.invalidationTracker.addObserver(
            object : InvalidationTracker.Observer(WIDGET_TABLES) {
                override fun onInvalidated(tables: Set<String>) {
                    changes.tryEmit(Unit)
                }
            },
        )
        scope.launch { changes.debounce(500).collect { rebuildIfPlaced() } }
        changes.tryEmit(Unit)
    }

    suspend fun rebuildIfPlaced() {
        if (!WidgetStore.hasAnyWidget(context)) return
        runCatching { WidgetStore.write(context, build().toString()) }
        WidgetStore.notifyAll(context)
    }

    private suspend fun build(): JSONObject {
        val db = database.openHelper.readableDatabase
        val today = dateKey()
        val jsDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1

        fun rows(sql: String, vararg args: Any?): List<Map<String, Any?>> =
            db.query(sql, args).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(
                            (0 until c.columnCount).associate { i ->
                                c.getColumnName(i) to when {
                                    c.isNull(i) -> null
                                    c.getType(i) == android.database.Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                                    else -> c.getString(i)
                                }
                            },
                        )
                    }
                }
            }

        val savedTimers = JSONArray().apply {
            rows("select id, label, durationSeconds from timers where deleted = 0 and showInWidget = 1 order by sortOrder").forEach {
                put(JSONObject().put("id", it["id"]).put("label", it["label"]).put("durationSeconds", it["durationSeconds"]))
            }
        }
        val running = rows("select id, label, endsAt from timer_runs where status = 'running' order by startedAt desc limit 1").firstOrNull()
        val nextAlarm = getNextAlarmOccurrence(alarmsDao.getEnabledAlarms())?.first

        val sheets = rows("select id, name, icon from rule_sheets where deleted = 0 order by sortOrder")
        val items = rows("select id, sheetId, text from rule_items where deleted = 0 order by sortOrder").groupBy { it["sheetId"] }
        val ruleSheets = JSONArray().apply {
            sheets.forEach { sheet ->
                val own = items[sheet["id"]].orEmpty()
                put(
                    JSONObject().put("id", sheet["id"]).put("name", sheet["name"]).put("icon", sheet["icon"])
                        .put("items", JSONArray().apply { own.take(WIDGET_LIST_LIMIT).forEach { put(JSONObject().put("id", it["id"]).put("text", it["text"])) } })
                        .put("itemCount", own.size),
                )
            }
        }

        // Solo las rutinas que tocan hoy: un widget con todas sería una lista de cosas que no hay que hacer.
        val todays = rows("select id, name, icon, color, daysOfWeek from routines where deleted = 0 and active = 1 order by sortOrder")
            .filter { isDueOn(it["daysOfWeek"] as String?, jsDay) }
        val tasks = rows("select id, routineId, title from routine_tasks where deleted = 0 order by sortOrder").groupBy { it["routineId"] }
        val checked = rows(
            "select tl.taskId from routine_task_logs tl join routine_logs l on l.id = tl.routineLogId " +
                "where tl.deleted = 0 and tl.checked = 1 and l.deleted = 0 and l.date = ?",
            today,
        ).map { it["taskId"] }.toSet()
        val routines = JSONArray().apply {
            todays.forEach { routine ->
                val own = tasks[routine["id"]].orEmpty()
                put(
                    JSONObject().put("id", routine["id"]).put("name", routine["name"]).put("icon", routine["icon"]).put("color", routine["color"] ?: JSONObject.NULL)
                        .put("tasks", JSONArray().apply { own.take(WIDGET_LIST_LIMIT).forEach { put(JSONObject().put("id", it["id"]).put("title", it["title"]).put("checked", it["id"] in checked)) } })
                        .put("taskCount", own.size)
                        .put("checkedCount", own.count { it["id"] in checked }),
                )
            }
        }

        // Con día de hoy o anterior, sin terminar y en un tablero (el backlog no es "hoy").
        val open = rows(
            "select t.id, t.title, t.dueDate, p.name as projectName, p.color as projectColor from todos t " +
                "left join projects p on p.id = t.projectId " +
                "where t.deleted = 0 and t.dueDate is not null and t.dueDate <= ? and t.columnId != 'backlog' and t.completedAt is null " +
                "order by t.dueDate, t.sortOrder",
            today,
        )
        val todayTodos = JSONArray().apply {
            open.take(WIDGET_LIST_LIMIT).forEach {
                put(
                    JSONObject().put("id", it["id"]).put("title", it["title"]).put("projectName", it["projectName"] ?: "")
                        .put("projectColor", it["projectColor"] ?: JSONObject.NULL).put("overdue", (it["dueDate"] as String) < today),
                )
            }
        }

        val projects = JSONArray().apply {
            rows("select id, name, color, columns from projects where deleted = 0 order by sortOrder").forEach {
                put(
                    JSONObject().put("id", it["id"]).put("name", it["name"]).put("color", it["color"] ?: JSONObject.NULL)
                        .put("todoColumnId", todoColumnId(parseColumns(it["columns"] as String)) ?: "todo"),
                )
            }
        }

        return JSONObject()
            .put("updatedAt", nowIso())
            .put("savedTimers", savedTimers)
            .put("runningTimer", running?.let { JSONObject().put("id", it["id"]).put("label", it["label"]).put("endsAt", it["endsAt"]) } ?: JSONObject.NULL)
            .put("nextAlarm", nextAlarm?.let { JSONObject().put("id", it.id).put("label", it.label).put("time", it.time) } ?: JSONObject.NULL)
            .put("ruleSheets", ruleSheets)
            .put("routines", routines)
            .put("todayTodos", todayTodos)
            .put("todayTodoCount", open.size)
            .put("projects", projects)
    }

    private companion object {
        /** Las tablas de las que bebe algún widget: un cambio en otra no merece reconstruir. */
        val WIDGET_TABLES = arrayOf(
            "rule_sheets", "rule_items", "routines", "routine_tasks", "routine_logs", "routine_task_logs",
            "timers", "timer_runs", "alarms", "todos", "projects",
        )
    }
}
