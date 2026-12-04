package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/**
 * La cabecera de todas las pantallas a las que se entra desde Inicio: una sola fila discreta,
 * con la flecha para volver a la izquierda, el nombre de la pantalla en pequeño en el centro,
 * y lo que la pantalla quiera a la derecha. El protagonismo es del contenido, no del título.
 *
 * El título va centrado en la fila entera, no en el hueco que dejan los lados: así queda en el
 * mismo sitio en todas las pantallas. Solo si ahí pisaría lo de un lado se corre al centro del
 * hueco libre; y si ni así cabe, se corta con puntos suspensivos.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    // Hueco hasta lo siguiente; las pantallas que ya separan su primer bloque lo ponen a 0.
    bottomSpacing: Dp = CheckinSpacing.lg,
    right: @Composable (() -> Unit)? = null,
) {
    Layout(
        modifier = modifier.fillMaxWidth().padding(bottom = bottomSpacing).heightIn(min = 36.dp),
        content = {
            Box {
                if (onBack != null) {
                    // Zona de toque más alta que la flecha; la flecha queda pegada al margen.
                    PressableScale(onClick = onBack, scaleTo = 0.9f) {
                        Box(modifier = Modifier.size(width = 28.dp, height = 36.dp), contentAlignment = Alignment.CenterStart) {
                            AppIcon("arrow-left", size = 20.dp, tint = CheckinTextMuted)
                        }
                    }
                }
            }
            Text(
                title,
                style = CheckinType.label.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CheckinText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md)) {
                right?.invoke()
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val left = measurables[0].measure(loose)
        val end = measurables[2].measure(loose)
        val width = constraints.maxWidth
        val gap = CheckinSpacing.sm.roundToPx()
        val centered = (width - 2 * (maxOf(left.width, end.width) + gap)).coerceAtLeast(0)
        // Cabe centrado: al centro de la fila. Si no (un lado muy ancho, como en Check-in), al
        // centro del hueco libre entre los dos lados, que es más ancho.
        val fitsCentered = measurables[1].maxIntrinsicWidth(constraints.maxHeight) <= centered
        val free = (width - left.width - end.width - 2 * gap).coerceAtLeast(0)
        val titlePlaceable = measurables[1].measure(loose.copy(maxWidth = if (fitsCentered) centered else free))
        val titleX = if (fitsCentered) (width - titlePlaceable.width) / 2 else left.width + gap + (free - titlePlaceable.width) / 2
        val height = maxOf(left.height, end.height, titlePlaceable.height, constraints.minHeight)
        layout(width, height) {
            left.placeRelative(0, (height - left.height) / 2)
            titlePlaceable.placeRelative(titleX, (height - titlePlaceable.height) / 2)
            end.placeRelative(width - end.width, (height - end.height) / 2)
        }
    }
}
