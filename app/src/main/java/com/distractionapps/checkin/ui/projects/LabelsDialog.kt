package com.distractionapps.checkin.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import com.distractionapps.checkin.ui.theme.QuickLabelColors

private fun Color.hex() = String.format("#%06X", 0xFFFFFF and toArgb())
private fun parseHex(hex: String) = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(QuickLabelColors.first())

/**
 * Spec (LabelsModal.tsx): las etiquetas de un proyecto — tocar una la abre
 * para cambiar nombre y color o borrarla, y abajo se crea una nueva. Borrar
 * una etiqueta la quita de las tareas al no encontrarse ya entre las vivas.
 */
@Composable
fun LabelsDialog(
    labels: List<ProjectLabelEntity>,
    onDismiss: () -> Unit,
    onCreate: (name: String, color: String) -> Unit,
    onUpdate: (ProjectLabelEntity, name: String, color: String) -> Unit,
    onDelete: (ProjectLabelEntity) -> Unit,
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(labels.isEmpty()) }

    ModalCard(onDismiss = onDismiss, topFraction = 0.12f) {
        Column {
            Text("Etiquetas", style = CheckinType.heading, modifier = Modifier.padding(bottom = CheckinSpacing.lg))
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                labels.forEach { label ->
                    if (editingId == label.id) {
                        LabelForm(
                            initialName = label.name,
                            initialColor = parseHex(label.color),
                            confirmLabel = "Guardar",
                            onCancel = { editingId = null },
                            onConfirm = { name, color -> onUpdate(label, name, color); editingId = null },
                            onDelete = { onDelete(label); editingId = null },
                        )
                    } else {
                        PressableScale(onClick = { editingId = label.id; creating = false }, scaleTo = 0.98f) {
                            Row(
                                modifier = Modifier.fillMaxWidth().background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.sm)).padding(CheckinSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
                            ) {
                                Box(modifier = Modifier.size(14.dp).background(parseHex(label.color), CircleShape))
                                Text(label.name, style = CheckinType.body, modifier = Modifier.weight(1f))
                                AppIcon("edit-2", size = 14.dp, tint = CheckinTextMuted)
                            }
                        }
                    }
                }
                if (creating) {
                    LabelForm(
                        initialName = "",
                        initialColor = QuickLabelColors.first(),
                        confirmLabel = "Crear",
                        onCancel = { creating = false },
                        onConfirm = { name, color -> onCreate(name, color); creating = false },
                        onDelete = null,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                if (!creating) {
                    AppButton(label = "+ Nueva etiqueta", onClick = { creating = true; editingId = null }, variant = ButtonVariant.SECONDARY, modifier = Modifier.weight(1f))
                }
                AppButton(label = "Cerrar", onClick = onDismiss, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LabelForm(
    initialName: String,
    initialColor: Color,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: (String, String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(initialName) }
    var color by remember { mutableStateOf(initialColor) }
    Column(
        modifier = Modifier.fillMaxWidth().border(1.dp, CheckinTextMuted.copy(alpha = 0.3f), RoundedCornerShape(CheckinRadius.md)).padding(CheckinSpacing.md),
        verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
    ) {
        CheckinTextField(value = name, onValueChange = { name = it }, placeholder = "Nombre", modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
            QuickLabelColors.forEach { swatch ->
                PressableScale(onClick = { color = swatch }, scaleTo = 0.9f) {
                    Box(
                        modifier = Modifier.size(26.dp).background(swatch, CircleShape)
                            .then(if (swatch.toArgb() == color.toArgb()) Modifier.border(2.dp, CheckinText, CircleShape) else Modifier),
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onDelete != null) {
                PressableScale(onClick = onDelete, scaleTo = 0.95f) { Text("Eliminar", style = CheckinType.label.copy(color = CheckinDanger)) }
            }
            Box(modifier = Modifier.weight(1f))
            PressableScale(onClick = onCancel, scaleTo = 0.95f) { Text("Cancelar", style = CheckinType.label) }
            PressableScale(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), color.hex()) },
                scaleTo = 0.95f,
                modifier = Modifier.padding(start = CheckinSpacing.lg),
            ) { Text(confirmLabel, style = CheckinType.label.copy(color = CheckinText)) }
        }
    }
}
