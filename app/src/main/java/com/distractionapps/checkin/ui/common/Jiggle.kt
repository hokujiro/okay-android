package com.distractionapps.checkin.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.random.Random

/**
 * Balanceo de modo edición: un vaivén suave y simétrico de ±1°, con su propio
 * ritmo por tarjeta para que no se muevan todas a la vez. (La secuencia
 * asimétrica con pausa del original se veía a tirones en Android.) Al
 * desactivar, vuelve a 0° en 120ms.
 */
@Composable
fun Jiggle(active: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val periodMs = remember { 240 + Random.nextInt(60) }
    val startLeft = remember { Random.nextBoolean() }
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(active) {
        if (active) {
            val from = if (startLeft) -AMPLITUDE else AMPLITUDE
            rotation.animateTo(from, tween(periodMs / 2))
            rotation.animateTo(-from, infiniteRepeatable(tween(periodMs, easing = FastOutSlowInEasing), RepeatMode.Reverse))
        } else {
            rotation.animateTo(0f, tween(120))
        }
    }

    Box(modifier = modifier.graphicsLayer { rotationZ = rotation.value }) {
        content()
    }
}

private const val AMPLITUDE = 1f
