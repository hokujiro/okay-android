package com.distractionapps.checkin.ui.routines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.TimerEntity
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.Chip
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.SymbolField
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import kotlinx.coroutines.launch

private val BUMPS = listOf(60, 300, 600, 1800)

private fun builderLabel(totalSeconds: Int) = "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)

/**
 * Spec (TaskEditorModal.tsx): crear o editar una tarea de rutina — título,
 * icono y un temporizador guardado opcional. "+ Nuevo" monta uno sumando
 * minutos y lo crea de verdad (sale también en "Temporizadores rápidos").
 * Si se guarda con un temporizador a medio montar, se crea en ese momento
 * en vez de perderlo, igual que en el original.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    title: String,
    savedTimers: List<TimerEntity>,
    onCancel: () -> Unit,
    onSubmit: (title: String, symbol: String, timerId: String?) -> Unit,
    onCreateTimer: suspend (seconds: Int) -> TimerEntity,
    initialTitle: String = "",
    initialSymbol: String = "",
    initialTimerId: String? = null,
    onDelete: (() -> Unit)? = null,
) {
    var taskTitle by remember { mutableStateOf(initialTitle) }
    var symbol by remember { mutableStateOf(initialSymbol) }
    var timerId by remember { mutableStateOf(initialTimerId) }
    var extraTimers by remember { mutableStateOf(emptyList<TimerEntity>()) }
    var building by remember { mutableStateOf(false) }
    var builderSeconds by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val allTimers = (savedTimers + extraTimers).distinctBy { it.id }

    fun createFromBuilder(then: (TimerEntity) -> Unit) {
        if (builderSeconds == 0 || creating) return
        creating = true
        scope.launch {
            try {
                val created = onCreateTimer(builderSeconds)
                extraTimers = extraTimers + created
                timerId = created.id
                building = false
                builderSeconds = 0
                then(created)
            } finally {
                creating = false
            }
        }
    }

    fun submit() {
        if (taskTitle.isBlank() || creating) return
        if (building && builderSeconds > 0) {
            createFromBuilder { created -> onSubmit(taskTitle.trim(), symbol, created.id) }
        } else {
            onSubmit(taskTitle.trim(), symbol, timerId)
        }
    }

    ModalCard(onDismiss = onCancel, topFraction = 0.12f) {
        Column {
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text(title, style = CheckinType.heading, modifier = Modifier.padding(bottom = CheckinSpacing.lg))
                CheckinTextField(value = taskTitle, onValueChange = { taskTitle = it }, placeholder = "Ej. Meditar", modifier = Modifier.fillMaxWidth(), onSubmit = ::submit)

                Box(modifier = Modifier.padding(top = CheckinSpacing.lg)) {
                    SymbolField(value = symbol, onChange = { symbol = it }, fallback = "check-square")
                }

                Text(
                    "Temporizador (opcional)",
                    style = CheckinType.label.copy(color = CheckinTextMuted),
                    modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    Chip(label = "Sin timer", selected = timerId == null, onClick = { timerId = null; building = false; builderSeconds = 0 })
                    allTimers.forEach { timer ->
                        Chip(label = timer.label, selected = timerId == timer.id, onClick = { timerId = timer.id; building = false; builderSeconds = 0 })
                    }
                    if (!building) Chip(label = "+ Nuevo", onClick = { building = true })
                }

                if (building) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = CheckinSpacing.sm)
                            .border(BorderStroke(1.dp, CheckinBorder), RoundedCornerShape(CheckinRadius.md))
                            .padding(CheckinSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(builderLabel(builderSeconds), style = CheckinType.mono.copy(fontSize = 22.sp), modifier = Modifier.weight(1f))
                        PressableScale(onClick = { building = false; builderSeconds = 0 }, scaleTo = 0.9f) {
                            AppIcon("x", size = 18.dp, tint = CheckinTextMuted)
                        }
                        PressableScale(onClick = { createFromBuilder { } }, scaleTo = 0.95f, modifier = Modifier.padding(start = CheckinSpacing.md)) {
                            Text(
                                if (creating) "Creando…" else "Crear",
                                style = CheckinType.body.copy(
                                    color = if (builderSeconds == 0) CheckinTextMuted else CheckinText,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                        BUMPS.forEach { bump ->
                            PressableScale(onClick = { builderSeconds += bump }, scaleTo = 0.95f, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.md))
                                        .padding(vertical = CheckinSpacing.sm),
                                    contentAlignment = Alignment.Center,
                                ) { Text("+${bump / 60}'", style = CheckinType.mono.copy(fontSize = 13.sp)) }
                            }
                        }
                    }
                }
            }

            // Fuera del scroll: las acciones siempre a mano.
            Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                AppButton(label = "Cancelar", onClick = onCancel, variant = ButtonVariant.SECONDARY, modifier = Modifier.weight(1f))
                AppButton(label = "Guardar", onClick = ::submit, enabled = taskTitle.isNotBlank() && !creating, modifier = Modifier.weight(1f))
            }
            if (onDelete != null) {
                PressableScale(onClick = onDelete, scaleTo = 0.95f, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = CheckinSpacing.md)) {
                    Text("Eliminar tarea", style = CheckinType.body.copy(color = CheckinDanger))
                }
            }
        }
    }
}
