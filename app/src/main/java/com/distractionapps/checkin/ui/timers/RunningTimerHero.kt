package com.distractionapps.checkin.ui.timers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.TimerRunEntity
import com.distractionapps.checkin.data.db.entity.TimerRunStatus
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec UI §2/§11: tarjeta destacada del temporizador en curso, con pausa/reanudar y detener. */
@Composable
fun RunningTimerHero(run: TimerRunEntity, onPause: () -> Unit, onResume: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    val progress = rememberTimerProgress(run.startedAt, run.endsAt, run.remainingSeconds)
    androidx.compose.foundation.layout.Column(
        modifier = modifier.fillMaxWidth().background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.lg)).padding(CheckinSpacing.lg),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(run.label, style = CheckinType.label.copy(color = CheckinTextMuted))
            Text(progress.label, style = CheckinType.monoLarge.copy(color = CheckinText, fontSize = 22.sp))
        }
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.md).height(4.dp).background(CheckinInvert.copy(alpha = 0.15f), RoundedCornerShape(2.dp)),
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.fillMaxWidth(progress.progress).height(4.dp).background(CheckinInvert, RoundedCornerShape(2.dp)),
            )
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
            val isPaused = run.status == TimerRunStatus.PAUSED
            RoundIconButton(icon = if (isPaused) "play" else "pause", onClick = { if (isPaused) onResume() else onPause() })
            RoundIconButton(icon = "square", onClick = onCancel)
        }
    }
}

@Composable
private fun RoundIconButton(icon: String, onClick: () -> Unit) {
    PressableScale(onClick = onClick, scaleTo = 0.9f) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.size(40.dp).background(CheckinInvert, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(icon, size = 16.dp, tint = CheckinInvertText)
        }
    }
}
