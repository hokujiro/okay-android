package com.distractionapps.checkin.ui.timers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.domain.timers.formatDuration
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

private val BUMPS = listOf(60, 300, 600, 1800)

/** Spec (NewTimerModal.tsx): constructor inline de un temporizador — duración por botones +N', sin dial. */
@Composable
fun NewTimerModal(
    onCancel: () -> Unit,
    onStart: (seconds: Int, save: Boolean, saveToWidget: Boolean, label: String) -> Unit,
    onSave: (seconds: Int, saveToWidget: Boolean, label: String) -> Unit,
) {
    var seconds by remember { mutableIntStateOf(0) }
    var widgetFlag by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    ModalCard(onDismiss = onCancel, topFraction = 0.22f) {
        androidx.compose.foundation.layout.Column {
            Text("Nuevo temporizador", style = CheckinType.heading, modifier = Modifier.padding(bottom = CheckinSpacing.lg))

            CheckinTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = "Nombre (opcional, ej. Lavadora)",
                modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.lg),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(androidx.compose.foundation.BorderStroke(1.dp, CheckinBorder), RoundedCornerShape(CheckinRadius.md))
                    .padding(CheckinSpacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(formatDuration(seconds), style = CheckinType.monoLarge.copy(fontSize = 32.sp))
                Text(
                    "+ widget",
                    style = CheckinType.label.copy(color = if (widgetFlag) CheckinAccent else CheckinTextMuted),
                    modifier = Modifier.clickable { widgetFlag = !widgetFlag },
                )
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.lg), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                BUMPS.forEach { bump ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.md))
                            .clickable { seconds += bump }
                            .padding(vertical = CheckinSpacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+${bump / 60}'", style = CheckinType.mono.copy(color = CheckinText))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.sm), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                Box(
                    modifier = Modifier
                        .background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.pill))
                        .clickable { seconds = 0 }
                        .padding(vertical = CheckinSpacing.md, horizontal = CheckinSpacing.lg),
                ) {
                    Text("Borrar", style = CheckinType.body.copy(color = CheckinText))
                }
                AppButton(
                    label = "Guardar",
                    variant = ButtonVariant.SECONDARY,
                    enabled = seconds > 0,
                    onClick = { onSave(seconds, widgetFlag, name.trim().ifBlank { formatDuration(seconds) }) },
                    modifier = Modifier.weight(1f),
                )
            }

            AppButton(
                label = "Iniciar",
                enabled = seconds > 0,
                onClick = {
                    val trimmed = name.trim()
                    onStart(seconds, trimmed.isNotEmpty(), widgetFlag, trimmed.ifEmpty { formatDuration(seconds) })
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                "Cancelar",
                style = CheckinType.body.copy(color = CheckinTextMuted),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg).clickable(onClick = onCancel),
            )
        }
    }
}
