package com.distractionapps.checkin.ui.timers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val runIsoFormat = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
}

data class TimerProgress(val label: String, val progress: Float)

/** Spec (timers/useTimerProgress.ts): cuenta atrás + fracción 0..1, pausable. */
@Composable
fun rememberTimerProgress(startedAt: String, endsAt: String, pausedSeconds: Int?): TimerProgress {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(startedAt, endsAt, pausedSeconds) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val start = runCatching { runIsoFormat.get()!!.parse(startedAt)?.time }.getOrNull() ?: now
    val end = runCatching { runIsoFormat.get()!!.parse(endsAt)?.time }.getOrNull() ?: now
    val total = maxOf(1L, end - start)
    val remainingMs = if (pausedSeconds != null) pausedSeconds * 1000L else maxOf(0L, end - now)
    val totalSeconds = Math.round(remainingMs / 1000.0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return TimerProgress(
        label = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}",
        progress = (1f - remainingMs.toFloat() / total.toFloat()).coerceIn(0f, 1f),
    )
}
