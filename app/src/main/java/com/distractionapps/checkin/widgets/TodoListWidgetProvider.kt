package com.distractionapps.checkin.widgets

import com.distractionapps.checkin.R

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.widget.Toast

// The "Todos" board's To-do list on the home screen: scrollable, with a
// circle on each task that finishes it right there.
//
// The tick never opens the app. It's a broadcast back to this provider,
// which writes the row itself (TaskWriter) and redraws — the same trick
// DictateTaskActivity uses for adding, minus the activity, since ticking
// needs no input.
class TodoListWidgetProvider : AppWidgetProvider() {
  companion object {
    const val ACTION_COMPLETE = "com.distractionapps.checkin.widgets.COMPLETE_TODO"
    const val EXTRA_TODO_ID = "todo_id"
  }

  override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
    for (id in ids) manager.updateAppWidget(id, build(context, id))
    // The list's rows come from TodoListService, which only re-reads when
    // told to. Every redraw is because something changed, so always tell.
    manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
  }

  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != ACTION_COMPLETE) {
      super.onReceive(context, intent)
      return
    }
    val todoId = intent.getStringExtra(EXTRA_TODO_ID) ?: return
    val title = TaskWriter.completeTodo(context, todoId)
    if (title == null) {
      Toast.makeText(context, context.getString(R.string.okay_widget_complete_failed), Toast.LENGTH_SHORT).show()
      return
    }
    Toast.makeText(context, context.getString(R.string.okay_widget_done, title), Toast.LENGTH_SHORT).show()
    WidgetStore.notifyAll(context)
  }

  private fun build(context: Context, widgetId: Int): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.checkin_widget_todo_list)

    val count = TaskWriter.openTodos(context).size
    views.setTextViewText(R.id.widget_count, if (count == 0) "" else count.toString())

    // The adapter's intent carries the widget id in its data, so two of
    // these widgets don't share (and fight over) one factory.
    val service = Intent(context, TodoListService::class.java).apply {
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
      data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
    }
    @Suppress("DEPRECATION")
    views.setRemoteAdapter(R.id.widget_list, service)
    views.setEmptyView(R.id.widget_list, R.id.widget_empty)

    // One template for every row's circle; each row fills in its task id.
    // Mutable, because the fill-in is exactly what a mutable PendingIntent
    // is for.
    val complete = Intent(context, TodoListWidgetProvider::class.java).apply { action = ACTION_COMPLETE }
    views.setPendingIntentTemplate(
      R.id.widget_list,
      PendingIntent.getBroadcast(
        context,
        widgetId,
        complete,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
      )
    )

    views.setOnClickPendingIntent(R.id.widget_add, QuickAddTaskActivity.pendingIntent(context, 100 + widgetId))

    context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
      launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      views.setOnClickPendingIntent(
        R.id.widget_title,
        PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
      )
    }
    return views
  }
}

// Hands TodoListWidgetProvider's list its rows.
class TodoListService : android.widget.RemoteViewsService() {
  override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Factory(applicationContext)

  private class Factory(private val context: Context) : RemoteViewsFactory {
    private var todos: List<TaskWriter.OpenTodo> = emptyList()

    override fun onCreate() {}

    // Runs off the main thread, which is where a SQLite read belongs.
    override fun onDataSetChanged() {
      todos = TaskWriter.openTodos(context)
    }

    override fun onDestroy() {}

    override fun getCount() = todos.size

    override fun getViewAt(position: Int): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.checkin_widget_todo_item)
      val todo = todos.getOrNull(position) ?: return views
      views.setTextViewText(R.id.item_title, todo.title)
      // "Todos" tasks have no project, and a line saying so would be on
      // most rows for nothing.
      if (todo.projectName.isNullOrEmpty()) {
        views.setViewVisibility(R.id.item_project, android.view.View.GONE)
      } else {
        views.setViewVisibility(R.id.item_project, android.view.View.VISIBLE)
        // The project's colour is a card tint chosen to sit under white
        // text, so it's too dark to be text itself on this background.
        // It goes on a dot instead; the name stays grey.
        val label = android.text.SpannableString("●  ${todo.projectName}")
        todo.projectColor?.let { hex ->
          try {
            label.setSpan(
              android.text.style.ForegroundColorSpan(android.graphics.Color.parseColor(hex)),
              0,
              1,
              android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
          } catch (_: IllegalArgumentException) {
            // A colour Android can't parse leaves the dot grey.
          }
        }
        views.setTextViewText(R.id.item_project, label)
      }
      views.setOnClickFillInIntent(
        R.id.item_check,
        Intent().putExtra(TodoListWidgetProvider.EXTRA_TODO_ID, todo.id)
      )
      return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount() = 1

    override fun getItemId(position: Int) = todos.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()

    override fun hasStableIds() = true
  }
}
