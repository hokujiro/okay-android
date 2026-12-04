package com.distractionapps.checkin.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * Spec UI §1 (PressableScale.tsx): NO es un `clickable` con ripple — al
 * presionar, salta (sin rebote) a [scaleTo]; al soltar, espera a que hayan
 * pasado 90ms desde que se presionó (para que un tap rapidísimo igual se
 * note) y vuelve a 1 con un rebote pequeño.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PressableScale(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    scaleTo: Float = 0.96f,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    var pressStartedAtMs by remember { mutableLongStateOf(0L) }

    androidx.compose.runtime.LaunchedEffect(interactionSource) {
        interactionSource.interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressStartedAtMs = System.currentTimeMillis()
                    scale.animateTo(scaleTo, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1200f))
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val elapsed = System.currentTimeMillis() - pressStartedAtMs
                    if (elapsed in 0 until 90) delay(90 - elapsed)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 300f))
                }
            }
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        content()
    }
}
