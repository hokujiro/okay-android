package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.distractionapps.checkin.ui.theme.CheckinBg
import com.distractionapps.checkin.ui.theme.CheckinSpacing

/**
 * Insets del notch/status bar arriba, para pantallas que no usan [Screen]
 * completo (p.ej. una LazyColumn como raíz). Con edge-to-edge activado
 * (`enableEdgeToEdge()` en MainActivity) el contenido se dibuja detrás de
 * la status bar si no se pide esto explícitamente — de ahí que antes se
 * cortara arriba.
 */
@Composable
fun Modifier.topSafeArea(): Modifier = this.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))

/** Spec UI §1 (Screen.tsx): envoltorio raíz — bg + insets horizontales/superior, scroll opcional. */
@Composable
fun Screen(
    modifier: Modifier = Modifier,
    padded: Boolean = true,
    scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CheckinBg)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .then(if (padded) Modifier.padding(CheckinSpacing.lg) else Modifier),
        content = content,
    )
}
