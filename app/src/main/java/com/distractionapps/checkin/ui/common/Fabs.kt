package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/**
 * Borde de los botones flotantes oscuros. Son del gris de las tarjetas sobre un fondo casi negro
 * y, sin él, se perdían: un gris claro tenue, y una sombra debajo, los separan del contenido.
 */
private val FabOutline = CheckinTextMuted.copy(alpha = 0.5f)

private fun Modifier.darkFab(shape: Shape): Modifier =
    shadow(8.dp, shape).background(CheckinSurfaceElevated, shape).border(1.dp, FabOutline, shape)

data class SpeedDialAction(val icon: String, val label: String, val onClick: () -> Unit)

/**
 * Spec (SpeedDial.tsx): botón "+" que se expande hacia arriba en dos
 * acciones. Ancho fijo a DIAL_SIZE (56dp) — igual que el original
 * (absolute position anclada al botón principal) — para que las pastillas
 * de acción, que son más anchas, sobresalgan hacia la izquierda sin
 * ensanchar esta columna: si no, el stack de FABs (que se centra respecto
 * al hijo más ancho) se desplazaba al expandir el diálogo.
 */
@Composable
fun SpeedDial(actions: List<SpeedDialAction>, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.width(56.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
        if (expanded) {
            actions.forEach { action ->
                PressableScale(
                    onClick = { action.onClick(); onToggle() },
                    scaleTo = 0.95f,
                    modifier = Modifier.wrapContentWidth(Alignment.End, unbounded = true),
                ) {
                    Row(
                        modifier = Modifier
                            .darkFab(RoundedCornerShape(CheckinRadius.pill))
                            .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                    ) {
                        Text(action.label, style = CheckinType.label.copy(color = CheckinText))
                        AppIcon(action.icon, size = 16.dp, tint = CheckinText)
                    }
                }
            }
        }
        PressableScale(onClick = onToggle, scaleTo = 0.9f) {
            Box(
                modifier = Modifier
                    .height(56.dp).width(56.dp)
                    .background(CheckinInvert, CircleShape),
                contentAlignment = Alignment.Center,
            ) { AppIcon(if (expanded) "x" else "plus", size = 22.dp, tint = CheckinInvertText) }
        }
    }
}

/** Spec (MiniFab.tsx): botón flotante secundario, pequeño, con badge opcional. */
@Composable
fun MiniFab(icon: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, badge: Int? = null, inverted: Boolean = false) {
    PressableScale(onClick = onClick, scaleTo = 0.9f, modifier = modifier) {
        Box(
            modifier = Modifier
                .height(44.dp).width(44.dp)
                .then(if (inverted) Modifier.background(CheckinInvert, CircleShape) else Modifier.darkFab(CircleShape)),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(icon, size = 18.dp, tint = if (inverted) CheckinInvertText else CheckinText)
            if (badge != null && badge > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(CheckinInvert, CircleShape)
                        .padding(horizontal = 4.dp),
                ) {
                    Text(badge.toString(), style = CheckinType.caption.copy(color = CheckinInvertText))
                }
            }
        }
    }
}

/**
 * Botón flotante de una sola acción "añadir" (el "+" principal del SpeedDial,
 * sin acciones que desplegar). Va abajo a la derecha de cada sección.
 */
@Composable
fun AddFab(onClick: () -> Unit, modifier: Modifier = Modifier, icon: String = "plus") {
    PressableScale(onClick = onClick, scaleTo = 0.9f, modifier = modifier) {
        Box(
            modifier = Modifier
                .height(56.dp).width(56.dp)
                .background(CheckinInvert, CircleShape),
            contentAlignment = Alignment.Center,
        ) { AppIcon(icon, size = 22.dp, tint = CheckinInvertText) }
    }
}

/** Alto de la barra de abajo de Inicio (BottomNav, sin contar la barra del sistema). */
val BottomNavHeight = 64.dp

/**
 * Coloca los botones flotantes de una pantalla sin BottomNav a la misma altura
 * que en Inicio y Proyectos, como si la barra estuviera: pegados al borde
 * quedan demasiado abajo para el pulgar y bailan de una pantalla a otra.
 */
fun Modifier.floatingFabPadding(): Modifier =
    navigationBarsPadding().padding(start = CheckinSpacing.lg, end = CheckinSpacing.lg, bottom = BottomNavHeight + CheckinSpacing.lg)

/** Hueco al final de una lista para que el último elemento no quede bajo el botón flotante. */
val FabClearance = 88.dp + BottomNavHeight
