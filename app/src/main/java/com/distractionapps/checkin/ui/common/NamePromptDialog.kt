package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinType

private val weekdayShortLabels = listOf("D", "L", "M", "X", "J", "V", "S") // 0=domingo..6=sábado

/**
 * Spec (NamePromptModal.tsx): nombre + icono y días de la semana opcionales.
 * `onConfirm` recibe siempre el icono ("" si no se pide).
 */
@Composable
fun NamePromptDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, days: Set<Int>?, symbol: String) -> Unit,
    initialName: String = "",
    initialDays: Set<Int>? = null,
    withDays: Boolean = false,
    withSymbol: Boolean = false,
    initialSymbol: String = "",
    symbolFallback: String = "check-square",
    confirmLabel: String = "Guardar",
    placeholder: String = "Nombre",
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedDays by remember { mutableStateOf(initialDays ?: emptySet()) }
    var symbol by remember { mutableStateOf(initialSymbol) }
    fun confirm() {
        if (name.isNotBlank()) onConfirm(name.trim(), if (withDays) selectedDays else null, symbol)
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CheckinSurface, RoundedCornerShape(CheckinRadius.lg))
                .padding(CheckinSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
        ) {
            Text(title, style = CheckinType.heading)
            CheckinTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = placeholder,
                imeAction = ImeAction.Done,
                onSubmit = ::confirm,
                modifier = Modifier.fillMaxWidth(),
            )
            if (withSymbol) SymbolField(value = symbol, onChange = { symbol = it }, fallback = symbolFallback)
            if (withDays) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    weekdayShortLabels.forEachIndexed { day, label ->
                        DayToggle(
                            label = label,
                            selected = selectedDays.contains(day),
                            onClick = { selectedDays = if (selectedDays.contains(day)) selectedDays - day else selectedDays + day },
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                AppButton(label = "Cancelar", onClick = onDismiss, variant = ButtonVariant.GHOST, modifier = Modifier.weight(1f))
                AppButton(
                    label = confirmLabel,
                    onClick = ::confirm,
                    variant = ButtonVariant.PRIMARY,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DayToggle(label: String, selected: Boolean, onClick: () -> Unit) {
    PressableScale(onClick = onClick, scaleTo = 0.9f) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(32.dp)
                .background(if (selected) CheckinInvert else CheckinSurfaceElevated, androidx.compose.foundation.shape.CircleShape),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            Text(label, style = CheckinType.label.copy(color = if (selected) CheckinInvertText else CheckinText))
        }
    }
}
