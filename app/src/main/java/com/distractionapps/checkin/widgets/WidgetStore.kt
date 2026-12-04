package com.distractionapps.checkin.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject

// Where the widgets get their data.
//
// SharedPreferences, not the app's SQLite and not AsyncStorage: a widget
// is inflated by the launcher, in a process with no React Native in it, at
// moments the app has no say over — on boot, on a home-screen scroll,
// hours after the app was last opened. Shared prefs is the one store both
// sides can reach with no coordination.
//
// The whole snapshot is one JSON string, written as a unit. Splitting it
// into keys would let a widget catch a half-written update; a single
// putString can only ever be seen whole or not at all.
object WidgetStore {
  private const val PREFS = "expo_checkin_widgets"
  private const val SNAPSHOT_KEY = "snapshot_v1"

  private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun write(context: Context, json: String) {
    prefs(context).edit().putString(SNAPSHOT_KEY, json).apply()
  }

  fun read(context: Context): JSONObject? {
    val raw = prefs(context).getString(SNAPSHOT_KEY, null) ?: return null
    return try {
      JSONObject(raw)
    } catch (_: Exception) {
      // A snapshot written by a newer build, or a truncated one. Drawing
      // nothing beats crashing the launcher.
      null
    }
  }

  fun array(snapshot: JSONObject?, name: String): JSONArray =
    snapshot?.optJSONArray(name) ?: JSONArray()

  // Every widget class this module owns. Used both to redraw them all
  // after a snapshot write and to answer "is any of this on a home
  // screen".
  fun providers(): List<Class<*>> = listOf(
    RulesWidgetProvider::class.java,
    RoutinesWidgetProvider::class.java,
    TodosWidgetProvider::class.java,
    TodoListWidgetProvider::class.java,
    QuickAddWidgetProvider::class.java
  )

  fun widgetIds(context: Context, provider: Class<*>): IntArray =
    AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, provider))

  fun hasAnyWidget(context: Context): Boolean =
    providers().any { widgetIds(context, it).isNotEmpty() }

  // Asks the launcher to redraw every placed widget. Sent as the standard
  // update broadcast to each provider rather than by building views here,
  // so the providers stay the single place that knows how a widget looks.
  fun notifyAll(context: Context) {
    for (provider in providers()) {
      val ids = widgetIds(context, provider)
      if (ids.isEmpty()) continue
      val intent = Intent(context, provider).apply {
        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
      }
      context.sendBroadcast(intent)
    }
  }
}
