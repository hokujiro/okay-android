package com.distractionapps.checkin.ui.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.IconPickerDialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.domain.time.daysInMonth
import com.distractionapps.checkin.domain.time.firstWeekdayOffsetMondayFirst
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.HeatmapCalendar
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec (social/[id].tsx): calendario de días vistos + nota por día. */
@Composable
fun SocialContactScreen(contactId: String, onBack: () -> Unit, viewModel: SocialContactViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(contactId) { viewModel.select(contactId) }
    var pickingIcon by remember { mutableStateOf(false) }

    val days = remember(state.monthKey) { daysInMonth(state.monthKey) }
    val offset = remember(state.monthKey) { firstWeekdayOffsetMondayFirst(state.monthKey) }
    val metDays = remember(state.logs) { state.logs.map { it.date.takeLast(2).toInt() }.toSet() }

    Screen {
        ScreenHeader(title = "Social", onBack = onBack, bottomSpacing = 0.dp)
        // Tocar el icono lo cambia.
        Row(
            modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
        ) {
            state.contact?.let { contact ->
                PressableScale(onClick = { pickingIcon = true }, scaleTo = 0.9f) { ContactAvatar(contact.symbol, size = 44.dp) }
            }
            Text(state.contact?.name ?: "", style = CheckinType.title)
        }

        HeatmapCalendar(
            daysInMonth = days,
            firstWeekdayOffset = offset,
            levelForDay = { day -> if (day in metDays) 3 else null },
            selectedDay = state.selectedDay,
            onDayClick = { day -> viewModel.selectDay(if (state.selectedDay == day) null else day) },
            modifier = Modifier.fillMaxWidth(),
        )

        state.selectedDay?.let { day ->
            val log = state.logs.find { it.date.takeLast(2).toInt() == day }
            var note by remember(day, log?.note) { mutableStateOf(log?.note ?: "") }

            Text("Día $day", style = CheckinType.label, modifier = Modifier.padding(top = CheckinSpacing.lg))
            AppButton(
                label = if (day in metDays) "Visto" else "Marcar visto",
                variant = if (day in metDays) ButtonVariant.SECONDARY else ButtonVariant.PRIMARY,
                onClick = { viewModel.toggleDay(day) },
                modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm),
            )
            CheckinTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = "Nota de este encuentro",
                modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm),
            )
            AppButton(
                label = "Guardar nota",
                variant = ButtonVariant.SECONDARY,
                onClick = { viewModel.setNote(day, note) },
                modifier = Modifier.padding(top = CheckinSpacing.sm),
            )
        }
    }

    val contact = state.contact
    if (pickingIcon && contact != null) {
        IconPickerDialog(
            selected = contact.symbol,
            onDismiss = { pickingIcon = false },
            onPick = { viewModel.setSymbol(contact, it) },
        )
    }
}
