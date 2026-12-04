package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.distractionapps.checkin.ui.theme.CheckinType
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.domain.checkins.fgFor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.domain.checkins.grayscaleForStep
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinTextMuted

/**
 * Spec UI §1 (ScaleInput.tsx): selector real de una pregunta `scale`.
 * Tocar el paso ya seleccionado lo deselecciona (null). Los pasos van
 * numerados sobre un fondo neutro; solo el elegido toma su gris de la escala
 * (el mismo que pinta el Log), así el color dice algo en vez de decorar.
 */
@Composable
fun ScaleInput(
    steps: Int,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    minLabel: String = "",
    maxLabel: String = "",
) {
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (step in 1..steps) {
                val isSelected = selected == step
                val bg = if (isSelected) grayscaleForStep(step, steps) else CheckinSurfaceElevated
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(bg, RoundedCornerShape(CheckinRadius.sm))
                        .then(if (isSelected) Modifier else Modifier.border(BorderStroke(1.dp, CheckinBorder), RoundedCornerShape(CheckinRadius.sm)))
                        .clickable { onSelect(if (isSelected) null else step) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        step.toString(),
                        style = CheckinType.label.copy(
                            color = if (isSelected) fgFor(bg) else CheckinTextMuted,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
        if (minLabel.isNotBlank() || maxLabel.isNotBlank()) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(minLabel, style = CheckinType.caption.copy(fontSize = 11.sp))
                Text(maxLabel, style = CheckinType.caption.copy(fontSize = 11.sp))
            }
        }
    }
}
