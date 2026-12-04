package com.distractionapps.checkin.widgets

import com.distractionapps.checkin.R

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject

// The day's tasks, and a "+" that adds one for today.
//
// Unlike the other sheet widgets this one doesn't draw a sheet from the
// snapshot: it reads today's tasks from SQLite itself (TaskWriter), so a
// task added from its own "+" is on it the moment the box closes, with
// the app never opened.
class TodosWidgetProvider : SheetWidgetProvider() {
  override val snapshotKey = "todayTodos"
  override val emptyTextRes = R.string.okay_widget_empty_today

  override fun layoutId() = R.layout.checkin_widget_todos

  override fun rows(sheet: JSONObject): List<String> = emptyList()

  override fun build(context: Context): RemoteViews {
    val views = RemoteViews(context.packageName, layoutId())
    val todos = TaskWriter.todayTodos(context)

    views.setTextViewText(R.id.widget_title, context.getString(R.string.okay_widget_today))
    views.setTextViewText(R.id.widget_count, if (todos.isEmpty()) "" else todos.size.toString())

    val rowIds = intArrayOf(
      R.id.widget_row_0,
      R.id.widget_row_1,
      R.id.widget_row_2,
      R.id.widget_row_3,
      R.id.widget_row_4,
      R.id.widget_row_5
    )

    views.setViewVisibility(R.id.widget_empty, if (todos.isEmpty()) View.VISIBLE else View.GONE)
    if (todos.isEmpty()) views.setTextViewText(R.id.widget_empty, context.getString(emptyTextRes))

    for ((index, rowId) in rowIds.withIndex()) {
      val todo = todos.getOrNull(index)
      if (todo == null) {
        views.setViewVisibility(rowId, View.GONE)
        continue
      }
      // Overdue is marked, not hidden: a task you missed is the one most
      // worth seeing. The project's name trails the title so the line
      // still reads as the task first.
      val mark = if (todo.overdue) "!" else "·"
      val suffix = if (todo.projectName.isNullOrEmpty()) "" else "   ${todo.projectName}"
      views.setTextViewText(rowId, "$mark  ${todo.title}$suffix")
      views.setTextColor(rowId, if (todo.overdue) Color.parseColor("#E5726D") else Color.parseColor("#E8E8EA"))
      views.setViewVisibility(rowId, View.VISIBLE)
    }

    val hidden = todos.size - rowIds.size
    if (hidden > 0) {
      views.setTextViewText(R.id.widget_more, context.getString(R.string.okay_widget_more, hidden))
      views.setViewVisibility(R.id.widget_more, View.VISIBLE)
    } else {
      views.setViewVisibility(R.id.widget_more, View.GONE)
    }

    // The box, with today already set as the task's day.
    views.setOnClickPendingIntent(R.id.widget_add, QuickAddTaskActivity.pendingIntent(context, 500, forToday = true))
    applyTapTarget(context, views)
    return views
  }
}
