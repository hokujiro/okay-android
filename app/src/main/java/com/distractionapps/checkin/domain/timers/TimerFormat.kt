package com.distractionapps.checkin.domain.timers

/** Spec (timers/repo.ts::formatDuration): "{h}h{mm}" si hay horas, sino "{mm}:{ss}". */
fun formatDuration(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    if (hours > 0) return "${hours}h${minutes.toString().padStart(2, '0')}"
    return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}
