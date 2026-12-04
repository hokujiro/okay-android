package com.distractionapps.checkin.ui.timers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.data.db.entity.AlarmEntity
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec (LinkAlarmModal.tsx): elegir qué alarma existente vincular a esta rutina, o crear una nueva. */
@Composable
fun LinkAlarmModal(
    alarms: List<AlarmEntity>,
    currentRoutineId: String,
    onCancel: () -> Unit,
    onSelect: (String) -> Unit,
    onCreateNew: () -> Unit,
) {
    ModalCard(onDismiss = onCancel, topFraction = 0.18f, maxHeightFraction = 0.64f) {
        Column {
            Text("Vincular alarma", style = CheckinType.heading, modifier = Modifier.padding(bottom = CheckinSpacing.lg))

            if (alarms.isNotEmpty()) {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp).padding(bottom = CheckinSpacing.lg)) {
                    items(alarms, key = { it.id }) { alarm ->
                        val linkedHere = alarm.routineId == currentRoutineId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (linkedHere) CheckinSurfaceElevated else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(CheckinRadius.md))
                                .clickable { onSelect(alarm.id) }
                                .padding(vertical = CheckinSpacing.md, horizontal = CheckinSpacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(alarm.time, style = CheckinType.body.copy(color = CheckinText, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                                Text(
                                    alarm.label + if (alarm.routineId != null && !linkedHere) " · vinculada a otra rutina" else "",
                                    style = CheckinType.caption.copy(color = CheckinTextMuted),
                                )
                            }
                            if (linkedHere) AppIcon("check", size = 16.dp, tint = CheckinText)
                        }
                    }
                }
            } else {
                Text("Todavía no tienes alarmas.", style = CheckinType.body.copy(color = CheckinTextMuted), modifier = Modifier.padding(bottom = CheckinSpacing.lg))
            }

            AppButton(label = "+ Nueva alarma", variant = ButtonVariant.SECONDARY, onClick = onCreateNew, modifier = Modifier.fillMaxWidth())

            Text(
                "Cancelar",
                style = CheckinType.body.copy(color = CheckinTextMuted),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg).clickable(onClick = onCancel),
            )
        }
    }
}
