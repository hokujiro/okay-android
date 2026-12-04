package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinBg
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinTextMuted

/**
 * Spec UI §1 (EditBadge.tsx): botón "−" de borrar en modo edición, esquina sup-izq.
 * Con `archive`, círculo gris con el icono de archivar: quita sin borrar.
 */
@Composable
fun EditBadge(onClick: () -> Unit, modifier: Modifier = Modifier, archive: Boolean = false) {
    Box(
        modifier = modifier
            .offset(x = (-6).dp, y = (-6).dp)
            .size(24.dp)
            .background(if (archive) CheckinTextMuted else CheckinDanger, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (archive) {
            AppIcon(symbol = "archive", size = 12.dp, tint = CheckinBg)
        } else {
            AppIcon(symbol = "minus", size = 14.dp, tint = androidx.compose.ui.graphics.Color.White)
        }
    }
}
