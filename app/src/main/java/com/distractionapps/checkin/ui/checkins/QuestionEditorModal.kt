package com.distractionapps.checkin.ui.checkins

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinDanger
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.repository.PresetDraft
import com.distractionapps.checkin.data.repository.QuestionPayload
import com.distractionapps.checkin.domain.checkins.NumericKind
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.Chip
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import com.distractionapps.checkin.ui.theme.QuickLabelColors

private const val MIN_STEPS = 2
private const val MAX_STEPS = 10

private enum class TypeOption(val label: String) { SCALE("Escala"), LABELS("Etiquetas"), NUMERIC("Numérico") }

data class QuestionEditorInitial(
    val label: String,
    val scaleType: String,
    val scaleSteps: Int? = null,
    val stepLabels: List<String?> = emptyList(),
    val labelOptions: List<PresetDraft> = emptyList(),
    val numericKind: NumericKind = NumericKind.NUMBER,
)

private fun Color.toHex(): String = "#%06X".format(this.toArgb() and 0xFFFFFF)

/**
 * Una opción en el editor: una fila con su propio campo, en vez de una sola línea separada
 * por comas. `value` es el de la opción ya guardada (null si es nueva), así que renombrarla
 * no la desengancha de las respuestas que ya apuntan a ella.
 */
private class OptionRow(val value: String?, label: String, color: String?) {
    var label by mutableStateOf(label)
    var color by mutableStateOf(color)
}

/** Spec (QuestionEditorModal.tsx): crear o editar una pregunta de check-in. */
@Composable
fun QuestionEditorModal(
    presetType: String? = null,
    initial: QuestionEditorInitial? = null,
    title: String = "Nueva pregunta",
    submitLabel: String = "Crear",
    onCancel: () -> Unit,
    onSubmit: (label: String, payload: QuestionPayload) -> Unit,
) {
    var label by remember { mutableStateOf(initial?.label ?: "") }
    // Sin título no se puede crear: en vez de ignorar el toque en silencio, se marca el campo.
    var missingTitle by remember { mutableStateOf(false) }
    var type by remember {
        mutableStateOf(
            when (initial?.scaleType ?: presetType) {
                "scale" -> TypeOption.SCALE
                "numeric" -> TypeOption.NUMERIC
                else -> TypeOption.LABELS
            },
        )
    }
    var numericKind by remember { mutableStateOf(initial?.numericKind ?: NumericKind.NUMBER) }
    var steps by remember { mutableIntStateOf(initial?.scaleSteps ?: MIN_STEPS) }
    val stepLabels = remember {
        mutableStateMapOf<Int, String>().apply {
            initial?.stepLabels?.forEachIndexed { i, s -> if (!s.isNullOrBlank()) this[i] = s }
        }
    }
    val options = remember {
        mutableStateListOf<OptionRow>().apply { initial?.labelOptions?.forEach { add(OptionRow(it.value, it.label, it.color)) } }
    }
    // Lo que hay escrito en el campo de "añadir" de abajo.
    var newOption by remember { mutableStateOf("") }
    // La opción con los colores abiertos debajo; las demás solo enseñan su círculo.
    var colorsOpenFor by remember { mutableStateOf<OptionRow?>(null) }

    fun addOption() {
        val name = newOption.trim()
        if (name.isEmpty()) return
        options.add(OptionRow(null, name, null))
        newOption = ""
    }

    fun buildPayload(): QuestionPayload = when (type) {
        TypeOption.SCALE -> {
            val names = (0 until steps).map { stepLabels[it]?.trim().orEmpty() }
            QuestionPayload.Scale(
                steps = steps,
                minLabel = names.firstOrNull().orEmpty(),
                maxLabel = names.lastOrNull().orEmpty(),
                stepLabels = names.map { it.ifEmpty { null } },
            )
        }
        // Una opción que ya existía conserva su value (las respuestas apuntan a él); una nueva
        // usa su nombre como value, igual que la web. Con value nuevo en cada guardado, editar
        // borraba y recreaba todas las opciones y las respuestas viejas se quedaban sin nombre.
        // Lo que siga escrito en el campo de añadir cuenta también, para que Guardar no se coma
        // la última opción. Las filas vacías se van, y un nombre repetido solo cuenta una vez.
        TypeOption.LABELS -> QuestionPayload.Labels(
            (options.map { Triple(it.value, it.label.trim(), it.color) } + Triple(null, newOption.trim(), null))
                .filter { it.second.isNotEmpty() }
                .distinctBy { it.second }
                .map { (value, name, color) -> PresetDraft(value = value ?: name, label = name, color = color) },
        )
        TypeOption.NUMERIC -> QuestionPayload.Numeric(numericKind)
    }

    ModalCard(onDismiss = onCancel, topFraction = 0.12f, maxHeightFraction = 0.78f) {
        LazyColumn {
            item {
                Text(title, style = CheckinType.heading, modifier = Modifier.padding(bottom = CheckinSpacing.lg))
                Text(
                    "Título (así aparece en el check-in y en el Log)",
                    style = CheckinType.label.copy(color = CheckinTextMuted),
                    modifier = Modifier.padding(bottom = CheckinSpacing.sm),
                )
                CheckinTextField(
                    value = label,
                    onValueChange = { label = it; if (it.isNotBlank()) missingTitle = false },
                    placeholder = "Ej. ¿Cómo dormiste?",
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (missingTitle) Modifier.border(BorderStroke(1.dp, CheckinDanger), RoundedCornerShape(CheckinRadius.md)) else Modifier),
                )
                if (missingTitle) {
                    Text(
                        "Escribe un título para poder crearla",
                        style = CheckinType.caption.copy(color = CheckinDanger),
                        modifier = Modifier.padding(top = CheckinSpacing.xs),
                    )
                }

                if (presetType == null && initial == null) {
                    Text("Tipo", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                        TypeOption.entries.forEach { opt ->
                            Chip(label = opt.label, selected = type == opt, onClick = { type = opt })
                        }
                    }
                }

                if (type == TypeOption.SCALE) {
                    Text("Pasos", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.lg)) {
                        StepButton("−") { if (steps > MIN_STEPS) steps-- }
                        Text(steps.toString(), style = CheckinType.body.copy(fontWeight = FontWeight.Bold))
                        StepButton("+") { if (steps < MAX_STEPS) steps++ }
                    }
                    Column(modifier = Modifier.padding(top = CheckinSpacing.lg)) {
                        for (i in 0 until steps) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                                modifier = Modifier.padding(bottom = CheckinSpacing.sm),
                            ) {
                                Text((i + 1).toString(), style = CheckinType.mono.copy(fontSize = 13.sp, color = CheckinTextMuted), modifier = Modifier.width(16.dp))
                                CheckinTextField(
                                    value = stepLabels[i] ?: "",
                                    onValueChange = { stepLabels[i] = it },
                                    placeholder = if (i == 0) "Ej. Mal" else if (i == steps - 1) "Ej. Bien" else "Paso ${i + 1}",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                if (type == TypeOption.NUMERIC) {
                    Text("Formato", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                        NumericKind.entries.forEach { kind ->
                            Chip(label = kind.label, selected = numericKind == kind, onClick = { numericKind = kind })
                        }
                    }
                }

                if (type == TypeOption.LABELS) {
                    Text(
                        "Opciones",
                        style = CheckinType.label.copy(color = CheckinTextMuted),
                        modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm),
                    )
                    options.forEach { option ->
                        val open = colorsOpenFor === option
                        Column(modifier = Modifier.padding(bottom = CheckinSpacing.sm)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                                // El color de la opción; al tocarlo se abren las opciones debajo.
                                // Hueco hasta que se elige uno.
                                val current = option.color
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .then(if (open) Modifier.border(BorderStroke(2.dp, CheckinText), CircleShape) else Modifier)
                                        .clickable { colorsOpenFor = if (open) null else option },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .then(
                                                if (current != null) Modifier.background(Color(android.graphics.Color.parseColor(current)), CircleShape)
                                                else Modifier.border(BorderStroke(2.dp, CheckinTextMuted), CircleShape),
                                            ),
                                    )
                                }
                                CheckinTextField(
                                    value = option.label,
                                    onValueChange = { option.label = it },
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier.size(30.dp).clickable {
                                        options.remove(option)
                                        if (open) colorsOpenFor = null
                                    },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AppIcon("x", size = 18.dp, tint = CheckinTextMuted)
                                }
                            }
                            if (open) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                                    modifier = Modifier.padding(top = CheckinSpacing.sm, start = 30.dp + CheckinSpacing.sm),
                                ) {
                                    QuickLabelColors.forEach { color ->
                                        val hex = color.toHex()
                                        val selected = option.color == hex
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .then(if (selected) Modifier.border(BorderStroke(2.dp, CheckinText), CircleShape) else Modifier)
                                                .clickable { option.color = if (selected) null else hex },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(modifier = Modifier.size(22.dp).background(color, CircleShape))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // Se escribe, se pulsa Hecho en el teclado y pasa a ser una fila de arriba; el
                    // campo se queda con el foco para la siguiente.
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            AppIcon("plus", size = 18.dp, tint = CheckinTextMuted)
                        }
                        CheckinTextField(
                            value = newOption,
                            onValueChange = { newOption = it },
                            placeholder = if (options.isEmpty()) "Ej. Sí" else "Añadir opción",
                            imeAction = ImeAction.Done,
                            onSubmit = { addOption() },
                            modifier = Modifier.weight(1f),
                        )
                        // Mismo ancho que la × de las filas de arriba, para que los campos cuadren.
                        Box(modifier = Modifier.size(30.dp))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.xl)) {
                    AppButton(label = "Cancelar", onClick = onCancel, variant = ButtonVariant.SECONDARY, modifier = Modifier.weight(1f))
                    AppButton(
                        label = submitLabel,
                        onClick = { if (label.isNotBlank()) onSubmit(label.trim(), buildPayload()) else missingTitle = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StepButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(CheckinSurfaceElevated, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = CheckinType.body.copy(fontWeight = FontWeight.Bold))
    }
}
