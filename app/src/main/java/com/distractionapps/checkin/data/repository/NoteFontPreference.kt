package com.distractionapps.checkin.data.repository

import android.content.Context
import androidx.compose.ui.text.font.FontFamily
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Spec: `noteFont.ts`. Preferencia de lectura, device-local (no toca
 * `day_comments.comment`, la nota sigue siendo Markdown portable). Android
 * no trae Georgia ni Courier New — se usa el serif/monospace del sistema,
 * igual "fallback" que ya asumía el original en Android.
 */
enum class NoteFontId(val label: String, val family: FontFamily?, val lineHeightMultiplier: Float) {
    SYSTEM("Sistema", null, 1.45f),
    LITERATURE("Literatura", FontFamily.Serif, 1.7f),
    TYPEWRITER("Máquina", FontFamily.Monospace, 1.6f),
}

@Singleton
class NoteFontPreference @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("note_font", Context.MODE_PRIVATE)

    fun get(): NoteFontId = NoteFontId.entries.find { it.name == prefs.getString(KEY, null) } ?: NoteFontId.SYSTEM

    fun set(id: NoteFontId) {
        prefs.edit().putString(KEY, id.name).apply()
    }

    private companion object {
        const val KEY = "note_font_id"
    }
}
