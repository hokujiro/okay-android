package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.ui.profile.SyncStatusViewModel
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec (sync/InitialSyncBanner.tsx): sólo durante la primerísima sincronización (instalación o login nuevo). */
@Composable
fun InitialSyncBanner(modifier: Modifier = Modifier, viewModel: SyncStatusViewModel = hiltViewModel()) {
    val status by viewModel.status.collectAsState()
    if (!status.syncing || !status.initial) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = CheckinSpacing.xs),
        horizontalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            modifier = Modifier
                .background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.pill))
                .border(androidx.compose.foundation.BorderStroke(1.dp, CheckinBorder), RoundedCornerShape(CheckinRadius.pill))
                .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.xs),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = CheckinTextMuted)
            Text("Sincronizando tus datos…", style = CheckinType.label.copy(color = CheckinTextMuted))
        }
    }
}
