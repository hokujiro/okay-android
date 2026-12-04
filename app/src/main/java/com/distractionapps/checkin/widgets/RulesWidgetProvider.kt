package com.distractionapps.checkin.widgets

import com.distractionapps.checkin.R

import org.json.JSONObject

// A rule sheet: its name, and the rules on it. Rules have no done state —
// they're things you hold to, not things you finish — so there's nothing
// to tick and no progress to report, just the lines themselves.
class RulesWidgetProvider : SheetWidgetProvider() {
  override val snapshotKey = "ruleSheets"
  override val emptyTextRes = R.string.okay_widget_empty_rules

  override fun rows(sheet: JSONObject): List<String> {
    val items = sheet.optJSONArray("items") ?: return emptyList()
    return (0 until items.length()).mapNotNull { items.optJSONObject(it)?.optString("text") }
  }

  override fun totalCount(sheet: JSONObject) = sheet.optInt("itemCount", 0)

  override fun countLabel(sheet: JSONObject): String? {
    val count = sheet.optInt("itemCount", 0)
    return if (count == 0) null else count.toString()
  }
}
