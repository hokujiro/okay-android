package com.distractionapps.checkin.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.R
import com.distractionapps.checkin.ui.theme.CheckinBg
import com.distractionapps.checkin.ui.theme.CheckinText

@Composable
fun StartupSplash(start: Boolean, onFinished: () -> Unit) {
    val reveal = remember { Animatable(0f) }
    val opacity = remember { Animatable(1f) }
    val finish by rememberUpdatedState(onFinished)

    LaunchedEffect(start) {
        if (!start) return@LaunchedEffect
        reveal.animateTo(1f, tween(durationMillis = 760, easing = LinearEasing))
        opacity.animateTo(0f, tween(durationMillis = 190))
        finish()
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = opacity.value }
            .background(CheckinBg)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.okay_sun),
            contentDescription = null,
            modifier = Modifier.size(80.dp).graphicsLayer {
                val progress = FastOutSlowInEasing.transform(reveal.value)
                translationY = -32.dp.toPx() * progress
                rotationZ = 30f * progress
            },
        )

        Text(
            text = "okay",
            modifier = Modifier.graphicsLayer {
                val progress = FastOutSlowInEasing.transform(((reveal.value - 0.16f) / 0.54f).coerceIn(0f, 1f))
                alpha = progress
                translationY = (54 - 12 * progress).dp.toPx()
            },
            color = CheckinText,
            fontSize = 37.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-1.5).sp,
            maxLines = 1,
        )
    }
}
