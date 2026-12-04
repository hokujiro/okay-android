package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.domain.checkins.fgFor
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinType

/**
 * Chip con color propio (preguntas de check-in tipo `labels`). No leído
 * línea a línea del original (ver NATIVE_ANDROID_UI_SPEC.md §8) —
 * aproximación: relleno con el color cuando está seleccionado, solo borde
 * cuando no, texto con contraste automático (`fgFor`).
 */
@Composable
fun LabelChip(label: String, color: Color, selected: Boolean = true, onClick: () -> Unit = {}, modifier: Modifier = Modifier) {
    PressableScale(onClick = onClick, scaleTo = 0.92f, modifier = modifier) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .then(
                    if (selected) {
                        Modifier.background(color, RoundedCornerShape(CheckinRadius.pill))
                    } else {
                        Modifier
                            .background(CheckinSurface, RoundedCornerShape(CheckinRadius.pill))
                            .border(BorderStroke(1.dp, color), RoundedCornerShape(CheckinRadius.pill))
                    },
                )
                .padding(horizontal = CheckinSpacing.lg, vertical = CheckinSpacing.sm),
        ) {
            Text(text = label, style = CheckinType.label.copy(color = if (selected) fgFor(color) else color))
        }
    }
}
