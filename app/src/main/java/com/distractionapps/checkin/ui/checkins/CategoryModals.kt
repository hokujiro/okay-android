package com.distractionapps.checkin.ui.checkins

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec (CategoryModals.tsx): qué puede dibujarse un icono de categoría. */
val CategoryIcons = listOf(
    "activity", "users", "home", "star", "clock", "bookmark", "check-square", "tag",
)
const val UncategorizedIcon = "align-justify"

data class CategoryFormInitial(val id: String, val name: String, val icon: String)

@Composable
fun CategoryEditorModal(
    initial: CategoryFormInitial?,
    onCancel: () -> Unit,
    onSubmit: (name: String, icon: String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var icon by remember { mutableStateOf(initial?.icon ?: CategoryIcons[0]) }

    ModalCard(onDismiss = onCancel, topFraction = 0.18f) {
        Column {
            Text(if (initial != null) "Editar categoría" else "Nueva categoría", style = CheckinType.heading)
            CheckinTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = "Nombre (ej. Cuerpo)",
                modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg),
            )
            Text("Icono", style = CheckinType.label, modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                CategoryIcons.forEach { name2 ->
                    val selected = icon == name2
                    PressableScale(onClick = { icon = name2 }, scaleTo = 0.9f) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(if (selected) CheckinInvert else CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.sm)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(name2, size = 18.dp, tint = if (selected) CheckinInvertText else CheckinText)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.xl)) {
                AppButton(label = "Cancelar", onClick = onCancel, variant = ButtonVariant.SECONDARY, modifier = Modifier.weight(1f))
                AppButton(
                    label = if (initial != null) "Guardar" else "Crear",
                    onClick = { if (name.isNotBlank()) onSubmit(name.trim(), icon) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (onDelete != null) {
                PressableScale(onClick = onDelete, scaleTo = 0.95f, modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg)) {
                    Text(
                        "Eliminar categoría",
                        style = CheckinType.label.copy(color = CheckinDanger),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

data class CategoryOption(val id: String?, val name: String, val icon: String)

@Composable
fun CategoryPickerModal(
    questionLabel: String,
    categories: List<CategoryOption>,
    currentId: String?,
    onCancel: () -> Unit,
    onPick: (String?) -> Unit,
) {
    val options = categories + CategoryOption(null, "Sin categoría", UncategorizedIcon)
    ModalCard(onDismiss = onCancel, topFraction = 0.22f) {
        Column {
            Text("Mover a…", style = CheckinType.heading)
            Text(questionLabel, style = CheckinType.caption.copy(color = CheckinTextMuted), maxLines = 1, modifier = Modifier.padding(top = CheckinSpacing.xs, bottom = CheckinSpacing.lg))
            options.forEach { option ->
                val current = option.id == currentId
                PressableScale(onClick = { onPick(option.id) }, scaleTo = 0.97f, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (current) CheckinSurfaceElevated else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(CheckinRadius.sm))
                            .padding(vertical = CheckinSpacing.md, horizontal = CheckinSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(option.icon, size = 18.dp, tint = CheckinText)
                        Text(option.name, style = CheckinType.body, modifier = Modifier.weight(1f))
                        if (current) AppIcon("check", size = 16.dp, tint = CheckinTextMuted)
                    }
                }
            }
        }
    }
}
