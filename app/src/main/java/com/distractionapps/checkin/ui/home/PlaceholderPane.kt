package com.distractionapps.checkin.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.distractionapps.checkin.ui.common.topSafeArea
import com.distractionapps.checkin.ui.theme.CheckinType

/** Proyectos (Fase 4) y Perfil (Fase 3, login/sync) aún no existen — placeholder. */
@Composable
fun PlaceholderPane(title: String, subtitle: String) {
    Box(modifier = Modifier.fillMaxSize().topSafeArea(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = title, style = CheckinType.heading)
            Text(text = subtitle, style = CheckinType.caption)
        }
    }
}
