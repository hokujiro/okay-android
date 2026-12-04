package com.distractionapps.checkin.ui.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinRadius
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.data.db.entity.CheckinAnswerEntity
import com.distractionapps.checkin.data.db.entity.CheckinPresetEntity
import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.LabelChip
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.ScaleInput
import com.distractionapps.checkin.ui.theme.AutoLabelColors
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

data class CheckinDraftAnswer(val value: String, val custom: Boolean)

/**
 * Spec (DayCheckinModal.tsx): tocar un día pasado del calendario abre esto
 * — todas las preguntas a la vez, para rellenar el check-in que faltó ese
 * día (a diferencia del Check-in normal, que es una sola sesión en vivo).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayCheckinModal(
    date: String,
    questions: List<CheckinQuestionEntity>,
    presetsByQuestion: Map<String, List<CheckinPresetEntity>>,
    existingAnswers: List<CheckinAnswerEntity>,
    onRemoveAnswer: (String) -> Unit,
    onClose: () -> Unit,
    onSave: (List<Pair<CheckinQuestionEntity, CheckinDraftAnswer>>) -> Unit,
) {
    val drafts = remember(date) { mutableStateMapOf<String, CheckinDraftAnswer>() }

    ModalCard(onDismiss = onClose, topFraction = 0.1f, maxHeightFraction = 0.82f) {
        Column {
            Text(date, style = CheckinType.heading, modifier = Modifier.padding(bottom = CheckinSpacing.lg))
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(questions, key = { it.id }) { question ->
                    Column(modifier = Modifier.padding(bottom = CheckinSpacing.xl)) {
                        Text(question.label, style = CheckinType.label, modifier = Modifier.padding(bottom = CheckinSpacing.sm))
                        existingAnswers.filter { it.questionKey == question.questionKey }.forEach { answer ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                            ) {
                                Text(answer.createdAt.drop(11).take(5), style = CheckinType.caption.copy(color = CheckinTextMuted), modifier = Modifier.heightIn(min = 0.dp))
                                // Las de opciones guardan el id de la opción: se enseña su nombre.
                                val shown = answer.customText
                                    ?: presetsByQuestion[question.questionKey]?.find { it.value == answer.value }?.label
                                    ?: answer.value
                                Text(shown, style = CheckinType.body, modifier = Modifier.weight(1f))
                                PressableScale(onClick = { onRemoveAnswer(answer.id) }, scaleTo = 0.85f) {
                                    AppIcon("trash-2", size = 15.dp, tint = CheckinDanger)
                                }
                            }
                        }
                        val draft = drafts[question.id] ?: CheckinDraftAnswer("", false)
                        when (question.scaleType) {
                            "numeric" -> CheckinTextField(
                                value = draft.value,
                                onValueChange = { drafts[question.id] = CheckinDraftAnswer(it.replace(',', '.'), false) },
                                placeholder = "Número",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            "scale" -> ScaleInput(
                                steps = question.scaleSteps ?: 5,
                                selected = draft.value.toIntOrNull(),
                                onSelect = { step -> drafts[question.id] = CheckinDraftAnswer(step?.toString() ?: "", false) },
                                minLabel = question.scaleMinLabel ?: "",
                                maxLabel = question.scaleMaxLabel ?: "",
                            )
                            else -> {
                                val presets = presetsByQuestion[question.questionKey].orEmpty()
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                                    presets.forEachIndexed { index, preset ->
                                        val color = preset.color?.let { runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
                                            ?: AutoLabelColors[index % AutoLabelColors.size]
                                        LabelChip(
                                            label = preset.label,
                                            color = color,
                                            selected = !draft.custom && draft.value == preset.value,
                                            onClick = {
                                                drafts[question.id] = if (draft.value == preset.value && !draft.custom) CheckinDraftAnswer("", false) else CheckinDraftAnswer(preset.value, false)
                                            },
                                        )
                                    }
                                    PressableScale(onClick = { drafts[question.id] = CheckinDraftAnswer("", !draft.custom) }, scaleTo = 0.92f) {
                                        Row(
                                            modifier = Modifier
                                                .border(BorderStroke(1.dp, CheckinBorder), RoundedCornerShape(CheckinRadius.pill))
                                                .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
                                        ) {
                                            AppIcon("edit-2", size = 12.dp, tint = CheckinTextMuted)
                                            Text("Otra", style = CheckinType.label)
                                        }
                                    }
                                }
                                if (draft.custom) {
                                    CheckinTextField(
                                        value = draft.value,
                                        onValueChange = { drafts[question.id] = CheckinDraftAnswer(it, true) },
                                        placeholder = "Respuesta libre",
                                        modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                AppButton(label = "Cerrar", onClick = onClose, variant = ButtonVariant.SECONDARY, modifier = Modifier.weight(1f))
                AppButton(
                    label = "Guardar",
                    onClick = {
                        val answered = questions.mapNotNull { q -> drafts[q.id]?.takeIf { it.value.isNotBlank() }?.let { q to it } }
                        if (answered.isNotEmpty()) onSave(answered)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
