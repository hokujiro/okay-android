package com.distractionapps.checkin.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

// Paleta exacta de src/theme/theme.ts (único tema: oscuro). Ver NATIVE_ANDROID_SPEC.md §12.
val CheckinBg = Color(0xFF0A0A0A)
val CheckinSurface = Color(0xFF1C1C1E)
val CheckinSurfaceElevated = Color(0xFF242424)
val CheckinText = Color(0xFFF2F2F2)
val CheckinTextMuted = Color(0xFF8E8E93)
val CheckinAccent = Color(0xFFD9A05B)
val CheckinAccentText = Color(0xFF0A0A0A)
val CheckinOnAccent = Color(0xFF0A0A0A)
val CheckinInvert = Color(0xFFEDEDED)
val CheckinInvertText = Color(0xFF0A0A0A)
val CheckinDanger = Color(0xFFE5726D)
val CheckinDone = Color(0xFF8FBF6B)
val CheckinComplete = Color(0xFFF2F2F2)
val CheckinPartial = Color(0xFF5A5A5C)
val CheckinNone = Color(0xFF2A2A2C)
val CheckinBorder = Color(0xFF2C2C2E)

// AUTO_LABEL_COLORS: 16 colores de orden fijo, ciclados para opciones de check-in sin color explícito.
val AutoLabelColors: List<Color> = listOf(
    Color(0xFFD9A05B), Color(0xFF8FBF6B), Color(0xFFE5726D), Color(0xFF6BA3D9),
    Color(0xFFB98FD9), Color(0xFFD9C06B), Color(0xFF6BD9C0), Color(0xFFD98FB9),
    Color(0xFF8FA3D9), Color(0xFFD9A38F), Color(0xFFA3D98F), Color(0xFFD96BA3),
    Color(0xFF6B8FD9), Color(0xFFD9D96B), Color(0xFF8FD9D9), Color(0xFFBF8FD9),
)

// QUICK_LABEL_COLORS: 7 colores, uno por familia, para el selector rápido.
val QuickLabelColors: List<Color> = listOf(
    Color(0xFFD9A05B), Color(0xFF8FBF6B), Color(0xFFE5726D), Color(0xFF6BA3D9),
    Color(0xFFB98FD9), Color(0xFFD9C06B), Color(0xFF8E8E93),
)

// CARD_COLORS (src/components/cardColors.ts): tintes de proyecto, muy oscuros,
// los mismos que elige la web. "Sin color" es null.
val ProjectColors: List<String> = listOf("#3A2A2A", "#3A2F20", "#3A3620", "#223A26", "#1F323A", "#2A253A", "#3A2433")

/**
 * Fondo de un proyecto a partir de su color guardado. Los proyectos creados
 * antes con la paleta viva de etiquetas se oscurecen hacia la superficie para
 * quedar en la misma gama que ProjectColors en vez de desentonar.
 */
fun projectTint(hex: String?): Color? {
    val color = hex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: return null
    return if (color.luminance() > 0.08f) lerp(CheckinSurface, color, 0.2f) else color
}

/**
 * La muestra de un color de proyecto en el selector. Los de ProjectColors son fondos casi negros
 * y, pintados tal cual en un círculo, no se distinguen entre sí: aquí se enseña su mismo tono
 * con más luz y algo de saturación, para elegir por el tono. La tarjeta sigue usando projectTint.
 */
fun projectSwatch(hex: String): Color {
    val base = projectTint(hex) ?: return CheckinSurface
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(base.toArgb(), hsl)
    hsl[1] = maxOf(hsl[1], 0.35f)
    hsl[2] = 0.62f
    return Color(ColorUtils.HSLToColor(hsl))
}
