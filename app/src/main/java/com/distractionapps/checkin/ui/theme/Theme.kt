package com.distractionapps.checkin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Paridad exacta con el original: un solo tema (oscuro), sin modo claro (decisión ya tomada).
//
// `primary`/`secondary` NO son CheckinAccent: esos roles los usa Material3
// por defecto para el texto de TextButton (Guardar/Cancelar/Cerrar en cada
// AlertDialog) y el "on" de Switch. El original (Button.tsx) nunca usa el
// dorado de acento para botones genéricos — usa invert (blanco/negro) o
// texto plano — así que ponerlo aquí pintaba de amarillo todos los diálogos
// de la app. CheckinAccent sigue existiendo como color propio para los usos
// puntuales que sí lo referencian directamente (hoy, etiquetas, bordes...).
private val CheckinColorScheme = darkColorScheme(
    primary = CheckinText,
    onPrimary = CheckinInvertText,
    secondary = CheckinText,
    onSecondary = CheckinInvertText,
    background = CheckinBg,
    onBackground = CheckinText,
    surface = CheckinSurface,
    onSurface = CheckinText,
    surfaceVariant = CheckinSurfaceElevated,
    onSurfaceVariant = CheckinTextMuted,
    error = CheckinDanger,
    onError = CheckinText,
    outline = CheckinBorder,
)

@Composable
fun CheckinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CheckinColorScheme,
        shapes = CheckinShapes,
        content = content,
    )
}
