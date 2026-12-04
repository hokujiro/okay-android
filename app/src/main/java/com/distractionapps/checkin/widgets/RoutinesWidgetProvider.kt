package com.distractionapps.checkin.widgets

import com.distractionapps.checkin.R

import org.json.JSONObject

// Today's first routine and its tasks. Only routines today actually asks
// for reach the snapshot (see features/widget-bridge/sync.ts), so an empty
// widget here means a day off, not a missing routine.
class RoutinesWidgetProvider : SheetWidgetProvider() {
  override val snapshotKey = "routines"
  override val emptyTextRes = R.string.okay_widget_empty_routines

  override fun rows(sheet: JSONObject): List<String> {
    val tasks = sheet.optJSONArray("tasks") ?: return emptyList()
    return (0 until tasks.length()).mapNotNull { index ->
      val task = tasks.optJSONObject(index) ?: return@mapNotNull null
      // A tick drawn in text rather than as a checkbox: RemoteViews can
      // carry a CheckBox, but it would look tappable and isn't.
      val mark = if (task.optBoolean("checked")) "✓" else "·"
      "$mark  ${task.optString("title")}"
    }
  }

  override fun totalCount(sheet: JSONObject) = sheet.optInt("taskCount", 0)

  override fun countLabel(sheet: JSONObject): String {
    return "${sheet.optInt("checkedCount", 0)}/${sheet.optInt("taskCount", 0)}"
  }
}
