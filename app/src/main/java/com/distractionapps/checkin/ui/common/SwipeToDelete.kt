package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinBg
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinType
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ActionWidth = 88.dp
private const val DeleteThresholdFraction = 0.55f

/**
 * Spec UI §1 (SwipeToDelete.tsx): acción roja detrás, swipe parcial deja
 * revelado, swipe >=55% dispara delete al soltar con una vibración al
 * cruzar el umbral.
 */
@Composable
fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val actionWidthPx = with(density) { ActionWidth.toPx() }
    var rowWidthPx by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowWidthPx = it.size.width.toFloat().coerceAtLeast(1f) },
    ) {
        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
            Box(
                modifier = Modifier
                    .width(ActionWidth)
                    .fillMaxHeight()
                    .background(CheckinDanger)
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center,
            ) {
                Text("Eliminar", color = Color.White, style = CheckinType.label)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CheckinBg)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val threshold = rowWidthPx * DeleteThresholdFraction
                            scope.launch {
                                when {
                                    -offsetX >= threshold -> onDelete()
                                    -offsetX >= actionWidthPx / 2 -> offsetX = -actionWidthPx
                                    else -> offsetX = 0f
                                }
                            }
                            crossedThreshold = false
                        },
                        onDragCancel = { offsetX = 0f; crossedThreshold = false },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            offsetX = (offsetX + dragAmount).coerceIn(-rowWidthPx, 0f)
                            val threshold = rowWidthPx * DeleteThresholdFraction
                            val isPast = -offsetX >= threshold
                            if (isPast != crossedThreshold) {
                                crossedThreshold = isPast
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                    )
                }
                .offset { IntOffset(offsetX.roundToInt(), 0) },
        ) {
            content()
        }
    }
}
