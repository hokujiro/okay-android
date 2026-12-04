package com.distractionapps.checkin.widgets

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import com.distractionapps.checkin.data.db.CheckinDatabase
import com.distractionapps.checkin.di.AppEntryPoint
import dagger.hilt.EntryPoints
import org.json.JSONArray
import java.util.Locale
import java.util.UUID

// Reads and writes tasks from the widgets, outside any screen.
//
// Goes through the app's own Room database (same process, same singleton
// as the screens), with plain SQL so these queries stay a line-for-line
// match of the original's. Column names are Room's (camelCase). After a
// write, Room is told to re-check its tables so any open screen updates.
object TaskWriter {
  private fun database(context: Context): CheckinDatabase =
    EntryPoints.get(context.applicationContext, AppEntryPoint::class.java).database()

  private fun nowIso(): String = com.distractionapps.checkin.domain.time.nowIso()

  private fun <T> withDatabase(context: Context, readOnly: Boolean, block: (SupportSQLiteDatabase) -> T): T? =
    try {
      val room = database(context)
      val db = if (readOnly) room.openHelper.readableDatabase else room.openHelper.writableDatabase
      block(db).also { if (!readOnly) room.invalidationTracker.refreshVersionsAsync() }
    } catch (_: Exception) {
      // A widget that draws nothing (or a tap that does nothing) beats one
      // that takes the launcher down.
      null
    }

  // A project's lists, as the app stores them (projects.columns, JSON).
  // Null or unreadable is the default set, which is what the app falls
  // back to too.
  private fun columnIds(raw: String?): List<String> {
    if (raw.isNullOrEmpty()) return DEFAULT_COLUMNS
    return try {
      val array = JSONArray(raw)
      (0 until array.length()).mapNotNull { array.optJSONObject(it)?.optString("id")?.ifEmpty { null } }
        .ifEmpty { DEFAULT_COLUMNS }
    } catch (_: Exception) {
      DEFAULT_COLUMNS
    }
  }

  private val DEFAULT_COLUMNS = listOf("todo", "doing", "done")

  // The same two rules as src/features/projects/columns.ts: 'todo' or the
  // first list, 'done' or the last.
  private fun todoColumn(columns: List<String>) = if ("todo" in columns) "todo" else columns.first()
  private fun doneColumn(columns: List<String>) = if ("done" in columns) "done" else columns.last()

  // Today as the app writes it (dateKey in src/db/ids.ts): local, YYYY-MM-DD.
  fun today(): String = String.format(Locale.US, "%1\$tY-%1\$tm-%1\$td", System.currentTimeMillis())

  data class TodayTodo(val title: String, val projectName: String?, val overdue: Boolean)

  // What the Hoy widget lists: due today or before, unfinished, on a
  // board rather than in the backlog — the same rule as the snapshot's
  // todayTodos (src/features/widget-bridge/sync.ts). Read here rather
  // than from the snapshot so a task added from the widget's own "+"
  // shows up on it straight away, with the app closed.
  fun todayTodos(context: Context): List<TodayTodo> {
    val today = today()
    return withDatabase(context, readOnly = true) { db ->
      db.query(
        "select t.title, p.name, t.dueDate from todos t left join projects p on p.id = t.projectId " +
          "where t.deleted = 0 and t.completedAt is null and t.dueDate is not null and t.dueDate <= ? " +
          "and t.columnId != 'backlog' and (t.projectId is null or (p.id is not null and p.deleted = 0)) " +
          "order by t.dueDate, t.sortOrder",
        arrayOf(today)
      ).use { cursor ->
        val list = mutableListOf<TodayTodo>()
        while (cursor.moveToNext()) {
          list.add(TodayTodo(cursor.getString(0), if (cursor.isNull(1)) null else cursor.getString(1), cursor.getString(2) < today))
        }
        list
      }
    } ?: emptyList()
  }

  data class OpenTodo(val id: String, val title: String, val projectName: String?, val projectColor: String?)

  // Every unfinished task sitting in its board's To-do list, across every
  // project plus the project-less "Todos" ones — the first column of the
  // app's "Todos" board. Read from SQLite rather than the snapshot: the
  // list scrolls, so it can't be capped the way the snapshot is, and a
  // task ticked off here has to vanish without waiting for the app.
  fun openTodos(context: Context): List<OpenTodo> =
    withDatabase(context, readOnly = true) { db ->
      db.query(
        "select t.id, t.title, t.columnId, p.name, p.color, p.columns from todos t " +
          "left join projects p on p.id = t.projectId " +
          "where t.deleted = 0 and t.completedAt is null " +
          "and (t.projectId is null or (p.id is not null and p.deleted = 0)) " +
          "order by t.sortOrder"
      ).use { cursor ->
        val list = mutableListOf<OpenTodo>()
        while (cursor.moveToNext()) {
          val hasProject = !cursor.isNull(3)
          val columns = if (hasProject) columnIds(cursor.getString(5)) else DEFAULT_COLUMNS
          if (cursor.getString(2) != todoColumn(columns)) continue
          list.add(
            OpenTodo(
              id = cursor.getString(0),
              title = cursor.getString(1),
              projectName = if (hasProject) cursor.getString(3) else null,
              projectColor = if (cursor.isNull(4)) null else cursor.getString(4)
            )
          )
        }
        list
      }
    } ?: emptyList()

  // The widget's tick: into its board's Done, at the end, stamped — what
  // moveTodo in src/features/projects/repo.ts does for the app's own
  // checkbox. Returns the title it finished, for the toast.
  fun completeTodo(context: Context, id: String): String? =
    withDatabase(context, readOnly = false) { db ->
      val row = db.query(
        "select t.title, t.projectId, p.columns from todos t left join projects p on p.id = t.projectId where t.id = ?",
        arrayOf(id)
      ).use { cursor ->
        if (!cursor.moveToFirst()) null
        else Triple(cursor.getString(0), if (cursor.isNull(1)) null else cursor.getString(1), cursor.getString(2))
      } ?: return@withDatabase null
      val (title, projectId, rawColumns) = row
      val done = doneColumn(if (projectId == null) DEFAULT_COLUMNS else columnIds(rawColumns))

      val sortOrder = db.query(
        "select coalesce(max(sortOrder), 0) from todos where columnId = ? and deleted = 0 and " +
          (if (projectId == null) "projectId is null" else "projectId = ?"),
        if (projectId == null) arrayOf(done) else arrayOf(done, projectId)
      ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) + 1000 else 1000 }

      val now = nowIso()
      db.execSQL(
        "update todos set columnId = ?, sortOrder = ?, completedAt = ?, updatedAt = ? where id = ?",
        arrayOf<Any>(done, sortOrder, now, now, id)
      )
      title
    }

  // Returns true when the row actually landed.
  fun insertTodo(context: Context, title: String, projectId: String?, columnId: String, dueDate: String? = null): Boolean =
    withDatabase(context, readOnly = false) { db ->
      // Land at the end of its column, the same rule the app's own createTodo follows.
      val sortOrder = db.query(
        "select coalesce(max(sortOrder), 0) from todos where columnId = ? and deleted = 0 and " +
          (if (projectId == null) "projectId is null" else "projectId = ?"),
        if (projectId == null) arrayOf(columnId) else arrayOf(columnId, projectId)
      ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) + 1000 else 1000 }

      val now = nowIso()
      db.execSQL(
        "insert into todos (id, projectId, columnId, title, labelIds, color, completedAt, dueDate, note, sortOrder, createdAt, updatedAt, deleted) " +
          "values (?, ?, ?, ?, null, null, null, ?, null, ?, ?, ?, 0)",
        arrayOf<Any?>(UUID.randomUUID().toString(), projectId, columnId, title, dueDate, sortOrder, now, now)
      )
      true
    } ?: false
}
