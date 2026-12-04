package com.distractionapps.checkin.ui.timers

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.distractionapps.checkin.data.notifications.SYSTEM_SOUND

/** Cuánto suena la muestra: lo justo para reconocer el sonido. */
private const val PREVIEW_MS = 3_000L

/**
 * Muestra de un sonido al elegirlo. Suena por el mismo canal (alarma) que el
 * aviso de verdad, para que el volumen sea el que vas a oír. Tocar otro corta
 * el anterior; salir de la pantalla corta lo que suene.
 */
class SoundPreview(private val context: Context) {
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val stopRunnable = Runnable { stop() }

    fun play(soundId: String) {
        stop()
        val uri: Uri = if (soundId == SYSTEM_SOUND) {
            Settings.System.DEFAULT_NOTIFICATION_URI
        } else {
            val resId = context.resources.getIdentifier(soundId.removeSuffix(".wav"), "raw", context.packageName)
            if (resId == 0) return
            Uri.parse("android.resource://${context.packageName}/$resId")
        }
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(context, uri)
                setOnCompletionListener { stop() }
                prepare()
                start()
            }
        }.getOrNull()
        handler.postDelayed(stopRunnable, PREVIEW_MS)
    }

    fun stop() {
        handler.removeCallbacks(stopRunnable)
        player?.runCatching { if (isPlaying) stop(); release() }
        player = null
    }
}

@Composable
fun rememberSoundPreview(): SoundPreview {
    val context = LocalContext.current
    val preview = remember { SoundPreview(context.applicationContext) }
    DisposableEffect(preview) { onDispose { preview.stop() } }
    return preview
}
