package com.distractionapps.checkin.ui.projects

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.domain.projects.ProjectColumn
import com.distractionapps.checkin.domain.projects.parseLabelIds
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.Chip
import com.distractionapps.checkin.ui.common.LabelChip
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import com.distractionapps.checkin.ui.theme.projectTint
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es"))

/** "2026-11-24T12:00:00.000" o "2026-11-24" → "24 nov 2026"; null si no se entiende. */
private fun formatDay(iso: String?): String? = iso?.let {
    runCatching { LocalDateTime.parse(it.take(19)).format(dayFormat) }.getOrNull()
        ?: runCatching { LocalDate.parse(it.take(10)).format(dayFormat) }.getOrNull()
}

/**
 * Lo que se ve al tocar una tarea: su nombre, de qué proyecto es, cuándo se
 * creó y una nota libre que se escribe aquí mismo (se guarda al cerrar).
 * "Editar" cierra esto y abre TodoEditDialog.
 */
@Composable
fun TodoDetailDialog(
    todo: TodoEntity,
    project: ProjectEntity?,
    onDismiss: () -> Unit,
    onNoteChange: (String?) -> Unit,
    onEdit: () -> Unit,
) {
    var note by remember(todo.id) { mutableStateOf(todo.note ?: "") }
    fun saveNote() {
        val value = note.ifBlank { null }
        if (value != todo.note) onNoteChange(value)
    }

    ModalCard(onDismiss = { saveNote(); onDismiss() }, topFraction = 0.08f, maxWidth = 520.dp) {
        Box {
        Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md)) {
            // Hueco a la derecha para el lápiz, que va pegado a la esquina de la tarjeta.
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 28.dp)) {
                ProjectTag(project, modifier = Modifier.weight(1f, fill = false))
            }

            Text(todo.title, style = CheckinType.heading)

            val created = formatDay(todo.createdAt)
            val due = formatDay(todo.dueDate)
            if (created != null || due != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md)) {
                    if (created != null) MetaItem("clock", "Creada el $created")
                    if (due != null) MetaItem("calendar", "Para el $due")
                }
            }

            // Como el cuerpo de la nota del día: texto suelto sobre la tarjeta, sin caja.
            // El alto mínimo hace que tocar cualquier parte de esa zona empiece a escribir.
            BasicTextField(
                value = note,
                onValueChange = { note = it },
                textStyle = CheckinType.body.copy(color = CheckinText, lineHeight = 24.sp),
                cursorBrush = SolidColor(CheckinAccent),
                modifier = Modifier.fillMaxWidth().heightIn(min = 280.dp).padding(top = CheckinSpacing.sm),
                decorationBox = { inner ->
                    if (note.isEmpty()) Text("Añade una nota sobre esta tarea…", style = CheckinType.body.copy(color = CheckinTextMuted))
                    inner()
                },
            )
        }
        // El lápiz, en la esquina de verdad: sale del relleno de la tarjeta (24dp) y queda a 8dp del borde.
        PressableScale(
            onClick = { saveNote(); onEdit() },
            scaleTo = 0.9f,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 16.dp, y = (-16).dp),
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                AppIcon("edit-2", size = 18.dp, tint = CheckinTextMuted)
            }
        }
        }
    }
}

@Composable
private fun ProjectTag(project: ProjectEntity?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(projectTint(project?.color) ?: CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.pill))
            .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.xs + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs + 2.dp),
    ) {
        AppIcon(project?.icon?.ifBlank { "folder" } ?: "folder", size = 13.dp, tint = CheckinTextMuted)
        Text(
            project?.name ?: "Sin proyecto",
            style = CheckinType.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MetaItem(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs)) {
        AppIcon(icon, size = 12.dp, tint = CheckinTextMuted)
        Text(text, style = CheckinType.caption)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), style = CheckinType.caption.copy(fontSize = 11.sp, letterSpacing = 0.8.sp))
}

/**
 * Editor completo de una tarea: título, día, etiquetas y columna. Los cambios
 * de etiqueta y columna se aplican al tocarlos; título y día al guardar o
 * cerrar. La nota vive en TodoDetailDialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodoEditDialog(
    todo: TodoEntity,
    columns: List<ProjectColumn>,
    labels: List<ProjectLabelEntity>,
    onDismiss: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDueDateChange: (String?) -> Unit,
    onToggleLabel: (String) -> Unit,
    onMove: (String) -> Unit,
    onDelete: () -> Unit,
    onManageLabels: (() -> Unit)? = null,
) {
    var title by remember(todo.id) { mutableStateOf(todo.title) }
    var dueDate by remember(todo.id) { mutableStateOf(todo.dueDate) }
    val activeLabelIds = remember(todo.labelIds) { parseLabelIds(todo.labelIds) }

    fun saveAndClose() {
        if (title.isNotBlank() && title != todo.title) onTitleChange(title.trim())
        if (dueDate != todo.dueDate) onDueDateChange(dueDate)
        onDismiss()
    }

    ModalCard(onDismiss = ::saveAndClose, topFraction = 0.1f) {
        Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Editar tarea", style = CheckinType.heading, modifier = Modifier.weight(1f))
                PressableScale(onClick = ::saveAndClose, scaleTo = 0.9f) {
                    AppIcon("x", size = 18.dp, tint = CheckinTextMuted)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                SectionLabel("Título")
                // Como al crearla: el título baja de línea y no admite saltos.
                CheckinTextField(
                    value = title,
                    onValueChange = { title = it.replace("\n", " ") },
                    placeholder = "Título",
                    singleLine = false,
                    imeAction = ImeAction.Done,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                SectionLabel("Día")
                DueDatePill(dueDate = dueDate, onChange = { dueDate = it })
            }

            if (labels.isNotEmpty() || onManageLabels != null) {
                Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) { SectionLabel("Etiquetas") }
                        onManageLabels?.let { manage ->
                            PressableScale(onClick = manage, scaleTo = 0.95f) { Text("Gestionar", style = CheckinType.caption) }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.xs)) {
                        labels.forEach { label ->
                            val color = runCatching { Color(android.graphics.Color.parseColor(label.color)) }.getOrDefault(CheckinTextMuted)
                            LabelChip(label = label.name, color = color, selected = label.id in activeLabelIds, onClick = { onToggleLabel(label.id) })
                        }
                    }
                }
            }

            if (columns.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    SectionLabel("Columna")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.xs)) {
                        columns.forEach { column ->
                            Chip(label = column.name, selected = column.id == todo.columnId, onClick = { if (column.id != todo.columnId) onMove(column.id) })
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                // Solo el icono: la papelera roja ya dice "eliminar".
                PressableScale(onClick = onDelete, scaleTo = 0.9f) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        AppIcon("trash-2", size = 18.dp, tint = CheckinDanger)
                    }
                }
                Spacer(Modifier.weight(1f))
                AppButton(label = "Guardar", onClick = ::saveAndClose)
            }
        }
    }
}

/** Pastilla con el día de una tarea: tocarla abre el calendario de Android, la × lo quita. */
@Composable
internal fun DueDatePill(dueDate: String?, onChange: (String?) -> Unit) {
    val context = LocalContext.current
    fun pickDate() {
        val initial = dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
        DatePickerDialog(
            context,
            { _, year, month, day -> onChange(String.format("%04d-%02d-%02d", year, month + 1, day)) },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth,
        ).show()
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
        PressableScale(onClick = ::pickDate, scaleTo = 0.95f) {
            Row(
                modifier = Modifier
                    .background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.pill))
                    .padding(horizontal = CheckinSpacing.lg, vertical = CheckinSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            ) {
                AppIcon("calendar", size = 14.dp, tint = if (dueDate != null) CheckinText else CheckinTextMuted)
                Text(
                    formatDay(dueDate) ?: "Sin día",
                    style = CheckinType.label.copy(color = if (dueDate != null) CheckinText else CheckinTextMuted),
                )
            }
        }
        if (dueDate != null) {
            PressableScale(onClick = { onChange(null) }, scaleTo = 0.9f) {
                AppIcon("x", size = 14.dp, tint = CheckinTextMuted)
            }
        }
    }
}
