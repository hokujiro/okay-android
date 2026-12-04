package com.distractionapps.checkin.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.distractionapps.checkin.ui.theme.CheckinBg
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/**
 * Spec UI §8 (SideDrawer.tsx): panel que entra desde la izquierda, con scrim.
 *
 * Se dibuja en su propia ventana (Dialog), no como parte del árbol normal de
 * la pantalla: montado directamente dentro del HorizontalPager de Proyectos,
 * un `Box` normal con `fillMaxSize()` no llegaba a pintarse en pantalla (el
 * contenido se componía — confirmado con logs — pero nunca aparecía), muy
 * probablemente por cómo el pager mide/recorta cada página. Un Dialog evita
 * el problema por completo al vivir en su propia ventana, igual que el resto
 * de diálogos de la app (AlertDialog), que sí funcionaban bien ahí dentro.
 */
@Composable
fun SideDrawer(
    visible: Boolean,
    title: String,
    icon: String,
    onClose: () -> Unit,
    count: Int? = null,
    maxWidthCap: Dp = 320.dp,
    widthFraction: Float = 0.82f,
    // Cierra sin animación, de golpe, saltándose la transición de salida.
    // Se usa al soltar una tarjeta del backlog en una columna (ver
    // BacklogSwipeRow): el drawer ya estaba invisible, no tiene sentido
    // animar su salida.
    forceUnmounted: Boolean = false,
    // Invisible pero montado: mientras se arrastra una tarjeta del backlog al
    // tablero, el gesto vive en la ventana de este Dialog, así que no se puede
    // cerrar hasta que el dedo se levanta (ver BacklogSwipeRow).
    hidden: Boolean = false,
    // Botones flotantes propios de la columna, en la esquina de abajo a la derecha (sobre el
    // velo, donde estaban los de la pantalla): quien llama les pone su posición.
    floating: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (forceUnmounted) return
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = visible
    if (!transitionState.currentState && !transitionState.targetState) return

    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val drawerWidth = min(maxWidthCap, screenWidth * widthFraction)

    // La ventana del Dialog no siempre recibe los insets del sistema: la barra de navegación
    // se mide aquí fuera, en la pantalla, y los botones flotantes la usan tal cual.
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val dialogWindow = (LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        LaunchedEffect(dialogWindow) { dialogWindow?.setDimAmount(0f) }

        Box(modifier = Modifier.fillMaxSize().alpha(if (hidden) 0f else 1f)) {
            AnimatedVisibility(
                visibleState = transitionState,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(160)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xD9000000))
                        .clickable(onClick = onClose),
                )
            }

            AnimatedVisibility(
                visibleState = transitionState,
                modifier = Modifier.align(Alignment.CenterStart),
                enter = slideInHorizontally(tween(220)) { -it },
                exit = slideOutHorizontally(tween(160)) { -it },
            ) {
                Column(
                    modifier = Modifier
                        .width(drawerWidth)
                        .fillMaxHeight()
                        .background(CheckinBg, RoundedCornerShape(topEnd = CheckinRadius.lg, bottomEnd = CheckinRadius.lg))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .padding(top = CheckinSpacing.lg, start = CheckinSpacing.lg, end = CheckinSpacing.lg),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onClose),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(icon, size = 15.dp, tint = CheckinTextMuted)
                        Text(
                            title,
                            style = CheckinType.body.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(start = CheckinSpacing.sm).weight(1f),
                        )
                        if (count != null) {
                            Text(count.toString(), style = CheckinType.mono.copy(color = CheckinTextMuted))
                        }
                    }
                    // El panel llega hasta abajo del todo (bajo la barra del sistema): sin este hueco
                    // final, lo último de la lista quedaba tapado y parecía que el scroll tenía tope.
                    Box(modifier = Modifier.padding(top = CheckinSpacing.md).verticalScroll(rememberScrollState())) {
                        Box(Modifier.padding(bottom = navBarBottom + if (floating != null) FabClearance else CheckinSpacing.xl)) {
                            content()
                        }
                    }
                }
            }

            if (floating != null) {
                AnimatedVisibility(
                    visibleState = transitionState,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = navBarBottom)
                        .consumeWindowInsets(WindowInsets.navigationBars),
                    enter = fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.7f),
                    exit = fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.7f),
                ) { floating() }
            }
        }
    }
}
