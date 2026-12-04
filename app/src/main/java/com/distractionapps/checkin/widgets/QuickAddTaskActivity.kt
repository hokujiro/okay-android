package com.distractionapps.checkin.widgets

import com.distractionapps.checkin.R

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

// Typing a task from the home screen. A widget can't hold a text field —
// RemoteViews has no EditText — so the widget's button opens this: a
// small floating box with the keyboard already up, over whatever was on
// screen. The app itself never opens; the row is written straight into
// its database (TaskWriter) and the box goes away.
class QuickAddTaskActivity : Activity() {
  companion object {
    private const val PREFS = "expo_checkin_widgets"
    // The last project a task was filed into from here. Whoever adds three
    // work tasks in a row shouldn't pick "Trabajo" three times.
    private const val LAST_PROJECT_KEY = "quick_add_project"
    private const val REQUEST_SPEECH = 7302

    const val ACTION_OPEN = "com.distractionapps.checkin.widgets.OPEN_QUICK_ADD"
    const val ACTION_DICTATE = "com.distractionapps.checkin.widgets.OPEN_DICTATION"
    // Set by the Hoy widget's "+": the task gets today as its day.
    const val EXTRA_FOR_TODAY = "for_today"

    // What a widget button holds. A broadcast to QuickAddWidgetProvider,
    // which then starts the box — not the activity itself: an activity
    // PendingIntent tapped on a widget gets the launcher's "opening an
    // app" animation, which on ColorOS grows a rectangle in the icon's
    // background colour (white) over the whole screen before the box
    // shows up. Started from the receiver, there's no launch for the
    // launcher to animate.
    fun pendingIntent(context: Context, requestCode: Int, forToday: Boolean = false): PendingIntent {
      val intent = Intent(context, QuickAddWidgetProvider::class.java).apply {
        action = ACTION_OPEN
        putExtra(EXTRA_FOR_TODAY, forToday)
      }
      return PendingIntent.getBroadcast(
        context,
        1000 + requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
    }

    fun start(context: Context, forToday: Boolean) {
      context.startActivity(
        Intent(context, QuickAddTaskActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
          putExtra(EXTRA_FOR_TODAY, forToday)
        }
      )
    }

    // The mic buttons, for the same reason as above: a broadcast that then
    // starts the dictation, so the launcher has no app launch to animate.
    fun dictationPendingIntent(context: Context, requestCode: Int): PendingIntent {
      val intent = Intent(context, QuickAddWidgetProvider::class.java).apply { action = ACTION_DICTATE }
      return PendingIntent.getBroadcast(
        context,
        2000 + requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
    }

    // Dictation straight into "Todos", no box.
    fun startDictation(context: Context) {
      context.startActivity(
        Intent(context, DictateTaskActivity::class.java).apply {
          action = DictateTaskActivity.ACTION_DICTATE
          putExtra(DictateTaskActivity.EXTRA_COLUMN_ID, "todo")
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
        }
      )
    }
  }

  private data class Target(val id: String?, val name: String, val color: String?, val columnId: String)

  private lateinit var titleField: EditText
  private val chips = mutableListOf<Pair<Target, TextView>>()
  private var selected: Target? = null
  // Opened from the Hoy widget: the task is due today, and the box says so.
  private var forToday = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    noTransition(opening = true)
    setContentView(R.layout.checkin_quick_add_dialog)
    // Tapping the dim around the card is "never mind", like a modal.
    val scrim = findViewById<android.view.View>(R.id.quick_add_scrim)
    scrim.setOnClickListener { finish() }
    // Edge to edge (forced from Android 15), the keyboard no longer
    // shrinks the window — so the card is centred in what the keyboard
    // and the system bars leave free, by padding the scrim with them.
    // (Older Androids still resize the window for the keyboard, which
    // centres the card on its own.)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      scrim.setOnApplyWindowInsetsListener { view, insets ->
        val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
        view.setPadding(0, bars.top, 0, bars.bottom)
        insets
      }
    }
    @Suppress("DEPRECATION")
    window.setSoftInputMode(
      WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    )

    forToday = intent.getBooleanExtra(EXTRA_FOR_TODAY, false)
    if (forToday) {
      findViewById<TextView>(R.id.quick_add_heading).text = getString(R.string.okay_widget_new_task_today)
      findViewById<TextView>(R.id.quick_add_day).apply {
        text = String.format(Locale.getDefault(), getString(R.string.okay_widget_day_format), System.currentTimeMillis())
          .replaceFirstChar { it.uppercase() }
        visibility = android.view.View.VISIBLE
      }
    }

    titleField = findViewById(R.id.quick_add_title)
    titleField.setOnEditorActionListener { _, actionId, event ->
      val enter = event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
      if (actionId == EditorInfo.IME_ACTION_DONE || enter) {
        save()
        true
      } else {
        false
      }
    }
    // Multi-line so a long task wraps instead of scrolling sideways, but
    // Enter still means "add": nobody writes paragraphs into a to-do.
    titleField.setHorizontallyScrolling(false)
    titleField.maxLines = 4

    findViewById<TextView>(R.id.quick_add_save).setOnClickListener { save() }
    findViewById<TextView>(R.id.quick_add_cancel).setOnClickListener { finish() }
    findViewById<android.view.View>(R.id.quick_add_mic).setOnClickListener { dictate() }

    buildProjectChips()
    titleField.requestFocus()

    // With the system's animation off, the box would otherwise just pop
    // in; a short fade reads as the same modal the app shows.
    scrim.alpha = 0f
    scrim.animate().alpha(1f).setDuration(140).start()
  }

  override fun finish() {
    super.finish()
    noTransition(opening = false)
  }

  // Whatever the launcher or the system would animate on the way in or
  // out, skipped: see the theme (CheckinQuickAdd) for why.
  private fun noTransition(opening: Boolean) {
    if (Build.VERSION.SDK_INT >= 34) {
      overrideActivityTransition(if (opening) OVERRIDE_TRANSITION_OPEN else OVERRIDE_TRANSITION_CLOSE, 0, 0)
    } else {
      @Suppress("DEPRECATION")
      overridePendingTransition(0, 0)
    }
  }

  // "Todos" first — the board for tasks of no project, always a valid
  // place — then every project the app put in the snapshot.
  private fun buildProjectChips() {
    val container = findViewById<LinearLayout>(R.id.quick_add_projects)
    val targets = mutableListOf(Target(null, getString(R.string.okay_widget_all_board), null, "todo"))
    val projects = WidgetStore.array(WidgetStore.read(this), "projects")
    for (index in 0 until projects.length()) {
      val project = projects.optJSONObject(index) ?: continue
      targets.add(
        Target(
          project.optString("id"),
          project.optString("name"),
          project.optString("color").ifEmpty { null },
          project.optString("todoColumnId").ifEmpty { "todo" }
        )
      )
    }

    val last = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(LAST_PROJECT_KEY, null)
    for (target in targets) {
      val chip = TextView(this).apply {
        text = target.name
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        gravity = Gravity.CENTER
        setPadding(dp(14), 0, dp(14), 0)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply {
          marginEnd = dp(8)
        }
        setOnClickListener { select(target) }
      }
      container.addView(chip)
      chips.add(target to chip)
    }
    select(targets.firstOrNull { it.id == last } ?: targets.first())
  }

  private fun select(target: Target) {
    selected = target
    for ((t, chip) in chips) {
      val on = t == target
      val fill = if (on) Color.parseColor("#F2F2F4") else Color.parseColor("#2A2A2E")
      chip.background = GradientDrawable().apply {
        cornerRadius = dp(14).toFloat()
        setColor(fill)
      }
      chip.setTextColor(if (on) Color.parseColor("#141416") else Color.parseColor("#E8E8EA"))
      // A project's colour as a dot before its name: enough to recognise
      // it without painting every chip in a different colour.
      val dot = t.color?.let { hex ->
        try {
          GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(hex))
            setSize(dp(8), dp(8))
          }
        } catch (_: IllegalArgumentException) {
          null
        }
      }
      chip.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null)
      chip.compoundDrawablePadding = dp(6)
    }
  }

  private fun save() {
    val title = titleField.text.toString().trim()
    val target = selected ?: return
    if (title.isEmpty()) {
      finish()
      return
    }
    if (TaskWriter.insertTodo(this, title, target.id, target.columnId, if (forToday) TaskWriter.today() else null)) {
      getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(LAST_PROJECT_KEY, target.id).apply()
      // The To-do widget, if there is one, has to show it now — nothing
      // else will redraw it until the app next runs.
      WidgetStore.notifyAll(this)
      val message = when {
        target.id == null && forToday -> getString(R.string.okay_widget_added_today, title)
        target.id == null -> getString(R.string.okay_widget_added, title)
        forToday -> getString(R.string.okay_widget_added_to_today, target.name, title)
        else -> getString(R.string.okay_widget_added_to, target.name, title)
      }
      Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    } else {
      Toast.makeText(this, getString(R.string.okay_widget_save_failed), Toast.LENGTH_SHORT).show()
    }
    finish()
  }

  // The mic here fills the field rather than saving straight away: you're
  // already looking at the box, so a misheard word can be fixed first.
  private fun dictate() {
    val speech = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
      putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.okay_widget_new_task))
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }
    try {
      startActivityForResult(speech, REQUEST_SPEECH)
    } catch (_: Exception) {
      Toast.makeText(this, getString(R.string.okay_widget_no_speech), Toast.LENGTH_SHORT).show()
    }
  }

  override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode != REQUEST_SPEECH || resultCode != RESULT_OK) return
    val heard = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
    if (heard.isEmpty()) return
    val current = titleField.text.toString().trim()
    val text = if (current.isEmpty()) heard.replaceFirstChar { it.uppercase() } else "$current $heard"
    titleField.setText(text)
    titleField.setSelection(text.length)
  }

  private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
