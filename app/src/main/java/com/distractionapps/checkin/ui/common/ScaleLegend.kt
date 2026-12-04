package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.domain.checkins.grayscaleForStep
import com.distractionapps.checkin.ui.theme.CheckinTextMuted

/** Spec UI §1 (ScaleLegend.tsx): franjas de color por paso + labels. */
@Composable
fun ScaleLegend(steps: Int, modifier: Modifier = Modifier, minLabel: String = "", maxLabel: String = "", stepLabels: List<String?> = emptyList()) {
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (step in 1..steps) {
                Box(modifier = Modifier.weight(1f).height(16.dp).background(grayscaleForStep(step, steps)))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(minLabel, fontSize = 11.sp, color = CheckinTextMuted)
            Text(maxLabel, fontSize = 11.sp, color = CheckinTextMuted)
        }
        if (stepLabels.any { !it.isNullOrBlank() }) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (step in 1..steps) {
                    Text(
                        text = stepLabels.getOrNull(step - 1) ?: "",
                        fontSize = 9.sp,
                        color = CheckinTextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
