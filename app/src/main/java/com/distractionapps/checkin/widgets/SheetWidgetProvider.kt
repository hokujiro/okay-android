package com.distractionapps.checkin.widgets

import com.distractionapps.checkin.R

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject

// What rules and routines have in common: a title, a line count, and up to
// six lines. Each subclass only has to say which part of the snapshot it
// reads and how a line of it reads as text.
//
// A widget shows one sheet, not all of them — a home screen has room for a
// list, not for a list of lists. Which one is the first in the snapshot,
// which is the app's own order: the sheet you put at the top is the one
// you look at.
abstract class SheetWidgetProvider : AppWidgetProvider() {
  protected abstract val snapshotKey: String
  // A string resource, so it follows the device language.
  protected abstract val emptyTextRes: Int

  // The lines this sheet shows, already in display order.
  protected abstract fun rows(sheet: JSONObject): List<String>

  // The "3/7" kind of note beside the title. Null for no note at all.
  protected open fun countLabel(sheet: JSONObject): String? = null

  protected open fun title(sheet: JSONObject): String = sheet.optString("name")

  private val rowIds = intArrayOf(
    R.id.widget_row_0,
    R.id.widget_row_1,
    R.id.widget_row_2,
    R.id.widget_row_3,
    R.id.widget_row_4,
    R.id.widget_row_5
  )

  protected open fun layoutId(): Int = R.layout.checkin_widget_sheet

  override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
    for (id in ids) manager.updateAppWidget(id, build(context))
  }

  protected open fun build(context: Context): RemoteViews {
    val views = RemoteViews(context.packageName, layoutId())
    val snapshot = WidgetStore.read(context)
    val sheets: JSONArray = WidgetStore.array(snapshot, snapshotKey)
    val sheet = if (sheets.length() > 0) sheets.optJSONObject(0) else null

    if (sheet == null) {
      views.setTextViewText(R.id.widget_title, "Checkin")
      views.setTextViewText(R.id.widget_count, "")
      views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
      views.setTextViewText(R.id.widget_empty, context.getString(emptyTextRes))
      for (rowId in rowIds) views.setViewVisibility(rowId, View.GONE)
      views.setViewVisibility(R.id.widget_more, View.GONE)
      applyTapTarget(context, views)
      return views
    }

    views.setTextViewText(R.id.widget_title, title(sheet))
    views.setTextViewText(R.id.widget_count, countLabel(sheet) ?: "")
    views.setViewVisibility(R.id.widget_empty, View.GONE)

    val lines = rows(sheet)
    for ((index, rowId) in rowIds.withIndex()) {
      if (index < lines.size) {
        views.setTextViewText(rowId, lines[index])
        views.setViewVisibility(rowId, View.VISIBLE)
      } else {
        views.setViewVisibility(rowId, View.GONE)
      }
    }

    // The snapshot is capped before it ever gets here, so "more" counts
    // against the real total the app put in, not against what travelled.
    val total = totalCount(sheet)
    val hidden = total - lines.size
    if (hidden > 0) {
      views.setTextViewText(R.id.widget_more, context.getString(R.string.okay_widget_more, hidden))
      views.setViewVisibility(R.id.widget_more, View.VISIBLE)
    } else {
      views.setViewVisibility(R.id.widget_more, View.GONE)
    }

    applyTapTarget(context, views)
    return views
  }

  protected open fun totalCount(sheet: JSONObject): Int = rows(sheet).size

  // Tapping the body opens the app. Nothing here is actionable in place —
  // ticking a routine task from the widget would need a write path of its
  // own — so the whole surface is one target rather than a scatter of
  // dead pixels.
  protected open fun applyTapTarget(context: Context, views: RemoteViews) {
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    val pending = PendingIntent.getActivity(
      context,
      0,
      launch,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(R.id.widget_title, pending)
  }
}
