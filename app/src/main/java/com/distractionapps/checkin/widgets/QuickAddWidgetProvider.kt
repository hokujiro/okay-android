package com.distractionapps.checkin.widgets

import com.distractionapps.checkin.R

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

// The smallest widget: a "Nueva tarea" button. Draws nothing from the
// snapshot — there's nothing on it that changes — so all it does is wire
// its two targets.
class QuickAddWidgetProvider : AppWidgetProvider() {
  // Every widget's "+" and mic land here first (see
  // QuickAddTaskActivity.pendingIntent).
  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      QuickAddTaskActivity.ACTION_OPEN -> {
        QuickAddTaskActivity.start(context, intent.getBooleanExtra(QuickAddTaskActivity.EXTRA_FOR_TODAY, false))
        return
      }
      QuickAddTaskActivity.ACTION_DICTATE -> {
        QuickAddTaskActivity.startDictation(context)
        return
      }
    }
    super.onReceive(context, intent)
  }

  override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
    val views = RemoteViews(context.packageName, R.layout.checkin_widget_quick_add)
    views.setOnClickPendingIntent(R.id.widget_add, QuickAddTaskActivity.pendingIntent(context, 0))

    // The mic skips the box and dictates into "Todos" — the quick path
    // for when you can't or won't type.
    views.setOnClickPendingIntent(R.id.widget_mic, QuickAddTaskActivity.dictationPendingIntent(context, 0))
    for (id in ids) manager.updateAppWidget(id, views)
  }
}
