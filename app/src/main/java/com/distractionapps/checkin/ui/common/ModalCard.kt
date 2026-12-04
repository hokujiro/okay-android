package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface

/** Spec UI (ModalCard.tsx): tarjeta de formulario centrada a ancho fijo, no a todo lo ancho. */
@Composable
fun ModalCard(
    onDismiss: () -> Unit,
    topFraction: Float = 0.18f,
    maxWidth: Dp = 420.dp,
    maxHeightFraction: Float? = null,
    content: @Composable () -> Unit,
) {
    // Todos se cierran tocando fuera de la tarjeta. El Dialog ocupa toda la pantalla (sin ancho
    // de plataforma), así que el "fuera" del sistema nunca llega: lo detecta el fondo.
    val dismiss by rememberUpdatedState(onDismiss)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val topPadding = maxHeight * topFraction
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { dismiss() } }
                    .padding(top = topPadding, start = CheckinSpacing.xl, end = CheckinSpacing.xl),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        // Los toques dentro de la tarjeta no llegan al fondo.
                        .pointerInput(Unit) { detectTapGestures { } }
                        .fillMaxWidth()
                        .widthIn(max = maxWidth)
                        .then(if (maxHeightFraction != null) Modifier.heightIn(max = this@BoxWithConstraints.maxHeight * maxHeightFraction) else Modifier)
                        .background(CheckinSurface, RoundedCornerShape(CheckinRadius.lg))
                        .padding(CheckinSpacing.xl),
                ) {
                    content()
                }
            }
        }
    }
}
