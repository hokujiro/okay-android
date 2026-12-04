package com.distractionapps.checkin.ui.timers

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.Chip
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

private val DAY_CHIPS = listOf(1 to "L", 2 to "M", 3 to "X", 4 to "J", 5 to "V", 6 to "S", 0 to "D")

/** Spec (temporizadores/nueva-alarma.tsx): hora grande tocable, repetir por días, etiqueta, sonido, rutina opcional. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NuevaAlarmaScreen(
    alarmId: String?,
    presetRoutineId: String?,
    onBack: () -> Unit,
    viewModel: NuevaAlarmaViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    var pickingTime by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(alarmId) { viewModel.load(alarmId, presetRoutineId) }
    LaunchedEffect(state.deleted) { if (state.deleted) onBack() }
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    val hhmm = "${state.hour.toString().padStart(2, '0')}:${state.minute.toString().padStart(2, '0')}"

    Screen {
        ScreenHeader(title = if (alarmId != null) "Editar alarma" else "Nueva alarma", onBack = onBack)

        if (state.loaded) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.lg),
            ) {
                Text(
                    hhmm,
                    style = CheckinType.title.copy(fontSize = 56.sp, fontWeight = FontWeight.Light, color = CheckinText),
                    modifier = Modifier.clickable { pickingTime = true },
                )
                Text(
                    "Toca para cambiar la hora",
                    style = CheckinType.caption.copy(color = CheckinTextMuted),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            Text("Repetir", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                DAY_CHIPS.forEach { (value, label) ->
                    Chip(label = label, selected = value in state.days, onClick = { viewModel.toggleDay(value) })
                }
            }

            Text("Etiqueta", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm))
            CheckinTextField(value = state.label, onValueChange = viewModel::setLabel, placeholder = "Ej. Despertar", modifier = Modifier.fillMaxWidth())

            Text("Sonido", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm))
            val soundPreview = rememberSoundPreview()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                ALARM_SOUND_OPTIONS.forEach { (id, label) ->
                    Chip(label = label, selected = state.sound == id, onClick = { viewModel.setSound(id); soundPreview.play(id) })
                }
            }

            if (presetRoutineId == null && state.routines.isNotEmpty()) {
                Text(
                    "Vincular a una rutina (opcional)",
                    style = CheckinType.label.copy(color = CheckinTextMuted),
                    modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    Chip(label = "Ninguna", selected = state.routineId == null, onClick = { viewModel.setRoutineId(null) })
                    state.routines.forEach { routine ->
                        Chip(label = routine.name, selected = state.routineId == routine.id, onClick = { viewModel.setRoutineId(routine.id) })
                    }
                }
            }

            AppButton(
                label = "Guardar alarma",
                enabled = state.days.isNotEmpty(),
                onClick = { viewModel.save(alarmId) { onBack() } },
                modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.xl),
            )

            if (alarmId != null) {
                AppButton(
                    label = "Eliminar alarma",
                    variant = ButtonVariant.GHOST,
                    onClick = { confirmingDelete = true },
                    modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.md),
                )
            }
        }
    }

    if (pickingTime) {
        val timeState = rememberTimePickerState(initialHour = state.hour, initialMinute = state.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setTime(timeState.hour, timeState.minute)
                    pickingTime = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text("Cancelar") } },
            text = { TimePicker(state = timeState) },
        )
    }

    if (confirmingDelete && alarmId != null) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("¿Eliminar esta alarma?") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(alarmId) { onBack() } }) {
                    Text("Eliminar", color = com.distractionapps.checkin.ui.theme.CheckinDanger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Cancelar") } },
        )
    }
}
