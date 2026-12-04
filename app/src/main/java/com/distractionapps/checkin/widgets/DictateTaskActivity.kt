package com.distractionapps.checkin.widgets

import com.distractionapps.checkin.R

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import java.util.Locale

// The whole "add a task without opening the app" path.
//
// A widget can't hold a microphone or a text field — RemoteViews has no
// EditText and no way to record — so the one thing a widget button *can*
// do is start something. This is that something: an activity with no
// layout and a transparent theme, which immediately hands off to the
// system's own speech dialog, takes the words back, writes the row, and
// finishes. Checkin itself never appears; what you see is the recogniser
// over your home screen.
//
// Not a BroadcastReceiver, which would be the natural home for background
// work, because RecognizerIntent returns its result to an activity —
// there is no headless way to ask the system to listen.
class DictateTaskActivity : Activity() {
  companion object {
    const val ACTION_DICTATE = "com.distractionapps.checkin.widgets.DICTATE"
    const val EXTRA_PROJECT_ID = "project_id"
    const val EXTRA_PROJECT_NAME = "project_name"
    const val EXTRA_COLUMN_ID = "column_id"
    private const val REQUEST_SPEECH = 7301
  }

  private var projectId: String? = null
  private var projectName: String = ""
  private var columnId: String = "todo"

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    projectId = intent.getStringExtra(EXTRA_PROJECT_ID)
    projectName = intent.getStringExtra(EXTRA_PROJECT_NAME) ?: ""
    columnId = intent.getStringExtra(EXTRA_COLUMN_ID) ?: "todo"

    val speech = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      // The device's language, like the rest of the widget's text.
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
      putExtra(
        RecognizerIntent.EXTRA_PROMPT,
        if (projectName.isEmpty()) getString(R.string.okay_widget_new_task) else getString(R.string.okay_widget_new_task_in, projectName)
      )
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }

    try {
      startActivityForResult(speech, REQUEST_SPEECH)
    } catch (_: Exception) {
      // No speech recogniser on the device — rare, but it's a separate
      // app and it can be uninstalled.
      toast(getString(R.string.okay_widget_no_speech))
      finish()
    }
  }

  override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode != REQUEST_SPEECH) {
      finish()
      return
    }
    // Cancelled: say nothing. Backing out of the mic is a decision, not an
    // error, and a toast for it would be noise on the home screen.
    if (resultCode != RESULT_OK) {
      finish()
      return
    }

    val title = data
      ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
      ?.firstOrNull()
      ?.trim()
      .orEmpty()

    if (title.isEmpty()) {
      toast(getString(R.string.okay_widget_not_understood))
      finish()
      return
    }

    val written = TaskWriter.insertTodo(this, title, projectId, columnId)
    if (written) {
      // The widget is still on screen behind the dialog, so the new task
      // has to appear on it now — nothing else is going to redraw it
      // until the app next runs.
      WidgetStore.notifyAll(this)
      toast(if (projectName.isEmpty()) getString(R.string.okay_widget_added, title) else getString(R.string.okay_widget_added_to, projectName, title))
    } else {
      toast(getString(R.string.okay_widget_save_failed))
    }
    finish()
  }

  private fun toast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
  }
}
