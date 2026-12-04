package com.distractionapps.checkin.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlin.math.absoluteValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import com.distractionapps.checkin.ui.common.BottomNav
import com.distractionapps.checkin.ui.common.BottomNavItem
import kotlinx.coroutines.launch

private val bottomNavItems = listOf(
    BottomNavItem("hoy", "home", "Hoy"),
    BottomNavItem("todo", "columns", "Proyectos"),
    BottomNavItem("perfil", "user", "Perfil"),
)

/**
 * Pantalla de inicio real: 3 paneles (Hoy/Proyectos/Perfil) con
 * barra inferior custom — spec UI §2. Proyectos (Fase 4) y Perfil (Fase 3)
 * son placeholders por ahora. DESVIACIÓN DOCUMENTADA: el original hoistea
 * la cabecera (DayHeader) fuera del recorte del pager para que no se
 * deslice con el panel; aquí vive dentro de HoyPane, más simple por ahora.
 */
@Composable
fun HomeScreen(
    onOpenRoutine: (String) -> Unit,
    onOpenRuleSheet: (String) -> Unit,
    onOpenCheckin: () -> Unit,
    onOpenAnalisis: () -> Unit,
    onOpenNota: () -> Unit,
    onOpenTemporizadores: (tab: String?) -> Unit,
    onOpenProject: (String?) -> Unit,
    onOpenSocial: () -> Unit,
    onOpenCalendario: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        // Sin deslizar entre paneles: se cambia con la barra inferior. El deslizamiento
        // lateral lo usa Proyectos para pasar de un proyecto a otro.
        // Los tres paneles se componen desde el principio (beyondViewportPageCount): si no, Proyectos
        // se montaba (ViewModel, consultas, tableros) en mitad de la animación y daba un tirón.
        HorizontalPager(state = pagerState, userScrollEnabled = false, beyondViewportPageCount = 2, modifier = Modifier.weight(1f)) { page ->
            // Mientras se desliza, el panel que sale se atenúa y encoge un poco y el que entra
            // hace lo contrario: el cambio se lee como un paso suave, no como un barrido seco.
            // El avance se lee dentro de graphicsLayer (fase de dibujo): leído al componer,
            // recompondría cada panel entero en cada fotograma de la animación.
            Box(
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                    alpha = 1f - 0.35f * offset
                    val scale = 1f - 0.04f * offset
                    scaleX = scale
                    scaleY = scale
                },
            ) {
            when (page) {
                0 -> HoyPane(
                    onOpenRoutine = onOpenRoutine,
                    onOpenRuleSheet = onOpenRuleSheet,
                    onOpenCheckin = onOpenCheckin,
                    onOpenAnalisis = onOpenAnalisis,
                    onOpenNota = onOpenNota,
                    onOpenTemporizadores = onOpenTemporizadores,
                    onOpenSocial = onOpenSocial,
                )
                1 -> com.distractionapps.checkin.ui.projects.ProjectsPaneScreen(onOpenProject = onOpenProject, onOpenCalendar = onOpenCalendario)
                else -> com.distractionapps.checkin.ui.profile.PerfilScreen()
            }
            }
        }
        BottomNav(
            items = bottomNavItems,
            activeKey = bottomNavItems[pagerState.currentPage].key,
            onSelect = { key ->
                val index = bottomNavItems.indexOfFirst { it.key == key }
                scope.launch {
                    pagerState.animateScrollToPage(index, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
                }
            },
        )
    }
}
