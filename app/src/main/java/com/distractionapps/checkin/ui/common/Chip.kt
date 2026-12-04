package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec UI §1 (Chip.tsx): pastilla simple, sin color propio (eso lo tiene LabelChip). */
@Composable
fun Chip(label: String, selected: Boolean = false, onClick: () -> Unit = {}, modifier: Modifier = Modifier, icon: String? = null, tint: Color? = null) {
    // Con color propio (proyectos): apagado sin seleccionar, la versión clara de su tono al seleccionarlo.
    val bg = when {
        tint == null -> if (selected) CheckinInvert else CheckinSurface
        selected -> brighten(tint)
        else -> tint
    }
    val fg = when {
        selected -> CheckinInvertText
        tint != null -> CheckinTextMuted
        else -> CheckinText
    }
    PressableScale(onClick = onClick, scaleTo = 0.92f, modifier = modifier) {
        Row(
            modifier = Modifier
                .background(bg, RoundedCornerShape(CheckinRadius.pill))
                .padding(horizontal = CheckinSpacing.lg, vertical = CheckinSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs + 2.dp),
        ) {
            if (icon != null) AppIcon(icon, size = 14.dp, tint = fg)
            Text(text = label, style = CheckinType.label.copy(color = fg))
        }
    }
}

/** Mismo tono que un tinte oscuro de proyecto, pero claro: fondo de su chip seleccionado (texto negro encima). */
private fun brighten(tint: Color): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(tint.toArgb(), hsl)
    hsl[1] = hsl[1].coerceAtLeast(0.45f)
    hsl[2] = 0.74f
    return Color(ColorUtils.HSLToColor(hsl))
}
