package com.distractionapps.checkin.ui.checkins

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Snackbar
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.distractionapps.checkin.ui.common.MiniFab
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import com.distractionapps.checkin.ui.common.SpeedDialAction
import com.distractionapps.checkin.ui.common.SpeedDial
import com.distractionapps.checkin.ui.common.FabClearance
import com.distractionapps.checkin.ui.common.floatingFabPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.data.db.entity.CheckinPresetEntity
import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity
import com.distractionapps.checkin.domain.checkins.NumericKind
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.LabelChip
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.ScaleInput
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.Tile
import com.distractionapps.checkin.ui.theme.AutoLabelColors
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface CategoryFormState {
    data object New : CategoryFormState
    data class Edit(val initial: CategoryFormInitial) : CategoryFormState
}

/** Spec UI §5 (checkin.tsx): responder + CRUD de preguntas, con categorías como pager. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CheckinScreen(onBack: () -> Unit, onOpenAnalisis: () -> Unit, viewModel: CheckinViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()

    var choosingType by remember { mutableStateOf(false) }
    var addingToCategory by remember { mutableStateOf<String?>(null) }
    var addingQuestionType by remember { mutableStateOf<String?>(null) }
    var addingOpen by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<CheckinQuestionEntity?>(null) }
    var categoryForm by remember { mutableStateOf<CategoryFormState?>(null) }
    var movingQuestion by remember { mutableStateOf<CheckinQuestionEntity?>(null) }
    var dialExpanded by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()

    val pagerState = rememberPagerState(pageCount = { state.pages.size.coerceAtLeast(1) })
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { viewModel.refreshToday() }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(30_000)
        }
    }
    // Con una sola página (sin categorías) la pestaña no dice nada, ni editando.
    val showTabs = state.pages.size > 1

    Screen(scroll = false, padded = false) {
        Column(modifier = Modifier.padding(start = CheckinSpacing.lg, end = CheckinSpacing.lg, top = CheckinSpacing.lg)) {
            val es = Locale.forLanguageTag("es")
            val weekday = remember(now) { SimpleDateFormat("EEEE", es).format(now).replaceFirstChar { it.uppercase() } }
            val dayMonth = remember(now) { SimpleDateFormat("d 'de' MMMM", es).format(now) }

            ScreenHeader(title = "Check-in", onBack = onBack, bottomSpacing = 0.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.lg)) {
                    Text(
                        if (state.todaySessionsCount > 0) "${state.todaySessionsCount} hoy" else " ",
                        style = CheckinType.label.copy(color = CheckinTextMuted),
                    )
                    PressableScale(onClick = onOpenAnalisis, scaleTo = 0.9f) {
                        AppIcon("bar-chart-2", size = 20.dp, tint = CheckinTextMuted)
                    }
                    PressableScale(onClick = { viewModel.toggleEditing() }, scaleTo = 0.9f) {
                        Text(
                            if (state.editing) "Listo" else "Editar",
                            style = CheckinType.label.copy(
                                color = if (state.editing) CheckinText else CheckinTextMuted,
                                fontWeight = if (state.editing) FontWeight.Bold else FontWeight.Normal,
                            ),
                        )
                    }
                }
            }

            // La fecha manda, con la misma letra que el resto de la app: el día de la semana
            // en gris y el día en grande, igual que la cabecera de Inicio pero con más peso.
            Column(modifier = Modifier.padding(top = CheckinSpacing.xl, bottom = CheckinSpacing.xl)) {
                Text(
                    "TRACK YOUR DATA",
                    style = CheckinType.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp),
                )
                Text(
                    weekday,
                    style = CheckinType.body.copy(color = CheckinTextMuted, fontSize = 18.sp),
                    modifier = Modifier.padding(top = CheckinSpacing.md),
                )
                Text(
                    dayMonth,
                    style = CheckinType.title.copy(fontSize = 28.sp, lineHeight = 32.sp),
                )
            }

            if (showTabs) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = Modifier.padding(bottom = CheckinSpacing.lg)) {
                    items(state.pages, key = { it.categoryId ?: UncategorizedPageId }) { page ->
                        val index = state.pages.indexOf(page)
                        val active = index == pagerState.currentPage
                        val scope = androidx.compose.runtime.rememberCoroutineScope()
                        Row(
                            modifier = Modifier
                                .height(36.dp)
                                .background(if (active) CheckinInvert else CheckinSurface, RoundedCornerShape(999.dp))
                                .combinedClickable(
                                    onClick = {
                                        if (state.editing && active && page.categoryId != null) {
                                            categoryForm = CategoryFormState.Edit(CategoryFormInitial(page.categoryId, page.name, page.icon))
                                        } else {
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                        }
                                    },
                                    onLongClick = {
                                        if (page.categoryId != null) categoryForm = CategoryFormState.Edit(CategoryFormInitial(page.categoryId, page.name, page.icon))
                                    },
                                )
                                .padding(horizontal = if (active) CheckinSpacing.md else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(modifier = if (!active) Modifier.size(36.dp) else Modifier, contentAlignment = Alignment.Center) {
                                AppIcon(page.icon, size = 16.dp, tint = if (active) CheckinInvertText else CheckinTextMuted)
                            }
                            if (active) {
                                Text(page.name, style = CheckinType.label.copy(color = CheckinInvertText, fontWeight = FontWeight.Bold))
                                if (state.editing && page.categoryId != null) AppIcon("edit-2", size = 12.dp, tint = CheckinInvertText)
                            }
                        }
                    }
                }
            }
        }

        val pageFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
        // Tocar fuera de un campo lo cierra y baja el teclado.
        Box(modifier = Modifier.weight(1f).pointerInput(Unit) { detectTapGestures { pageFocusManager.clearFocus() } }) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { index ->
            val page = state.pages.getOrNull(index)
            // fillMaxSize: el pager centra en vertical lo que no ocupa la página entera,
            // y una lista corta acababa flotando en medio de la pantalla.
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = CheckinSpacing.lg),
                contentPadding = PaddingValues(bottom = FabClearance),
                verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
            ) {
                if (page != null) {
                    items(page.questions, key = { it.id }) { question ->
                        QuestionRow(
                            question = question,
                            presets = state.presetsByQuestion[question.questionKey].orEmpty(),
                            draft = viewModel.effectiveDraft(question.questionKey),
                            editing = state.editing,
                            lastValue = state.lastAnswers[question.questionKey]?.value,
                            lastAnsweredAt = state.lastAnswers[question.questionKey]?.createdAt,
                            canMove = state.categories.isNotEmpty(),
                            onPick = { viewModel.pick(question.questionKey, it) },
                            onCustom = { viewModel.custom(question.questionKey, it) },
                            onRemove = { viewModel.removeQuestion(question) },
                            onEdit = { editingQuestion = question },
                            onMove = { movingQuestion = question },
                        )
                    }
                    if (page.questions.isEmpty() && page.categoryId != null) {
                        item { Text("Aún no hay preguntas en ${page.name}.", style = CheckinType.body.copy(color = CheckinTextMuted), modifier = Modifier.padding(bottom = CheckinSpacing.lg)) }
                    }
                }
            }
        }

            // Pregunta nueva en la página visible; en modo edición también categorías.
            fun addQuestion() {
                addingToCategory = state.pages.getOrNull(pagerState.currentPage)?.categoryId
                choosingType = true
            }
            // Separados del borde inferior (barra de gestos) para alcanzarlos con el pulgar sin rozarla.
            val fabModifier = Modifier.align(Alignment.BottomEnd).floatingFabPadding()
            if (state.editing) {
                SpeedDial(
                    expanded = dialExpanded,
                    onToggle = { dialExpanded = !dialExpanded },
                    actions = listOf(
                        SpeedDialAction("help-circle", "Nueva pregunta") { addQuestion() },
                        SpeedDialAction("folder", "Nueva categoría") { categoryForm = CategoryFormState.New },
                    ),
                    modifier = fabModifier,
                )
            } else {
                // "+" pequeño y neutro encima; el botón principal es guardar.
                Column(
                    modifier = fabModifier,
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
                ) {
                    MiniFab(icon = "plus", label = "Nueva pregunta", onClick = ::addQuestion)
                    val timeLabel = remember(now) { SimpleDateFormat("HH:mm", Locale.US).format(now) }
                    SaveNowButton(
                        time = timeLabel,
                        onClick = {
                            // Se queda en la pantalla: el aviso confirma qué se ha guardado y cuándo.
                            val savedAt = SimpleDateFormat("HH:mm", Locale.US).format(Date())
                            viewModel.save {
                                snackbarScope.launch {
                                    snackbarHost.currentSnackbarData?.dismiss()
                                    snackbarHost.showSnackbar("Datos de hoy a las $savedAt guardados", duration = SnackbarDuration.Short)
                                }
                            }
                        },
                    )
                }
            }

            SnackbarHost(snackbarHost, modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = CheckinSpacing.lg, vertical = CheckinSpacing.sm)) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CheckinSurfaceElevated,
                    contentColor = CheckinText,
                    shape = RoundedCornerShape(CheckinRadius.sm),
                )
            }
        }
    }

    if (choosingType) {
        QuestionTypeDialog(
            onDismiss = { choosingType = false },
            onPick = { type ->
                choosingType = false
                addingQuestionType = type
                addingOpen = true
            },
        )
    }

    if (addingOpen) {
        QuestionEditorModal(
            presetType = addingQuestionType,
            onCancel = { addingOpen = false },
            onSubmit = { label, payload ->
                viewModel.createQuestion(label, payload, addingToCategory)
                addingOpen = false
            },
        )
    }

    editingQuestion?.let { question ->
        val presets = state.presetsByQuestion[question.questionKey].orEmpty()
        QuestionEditorModal(
            initial = QuestionEditorInitial(
                label = question.label,
                scaleType = question.scaleType,
                scaleSteps = question.scaleSteps,
                stepLabels = (1..(question.scaleSteps ?: 0)).map { step -> presets.find { it.value == step.toString() }?.label },
                labelOptions = presets.map { com.distractionapps.checkin.data.repository.PresetDraft(it.value, it.label, it.color) },
                numericKind = NumericKind.of(question),
            ),
            title = "Editar pregunta",
            submitLabel = "Guardar",
            onCancel = { editingQuestion = null },
            onSubmit = { label, payload ->
                viewModel.updateQuestion(question, label, payload)
                editingQuestion = null
            },
        )
    }

    categoryForm?.let { form ->
        CategoryEditorModal(
            initial = (form as? CategoryFormState.Edit)?.initial,
            onCancel = { categoryForm = null },
            onSubmit = { name, icon ->
                when (form) {
                    is CategoryFormState.New -> viewModel.createCategory(name, icon) {}
                    is CategoryFormState.Edit -> viewModel.renameCategory(
                        state.categories.find { it.id == form.initial.id } ?: return@CategoryEditorModal,
                        name,
                        icon,
                    )
                }
                categoryForm = null
            },
            onDelete = if (form is CategoryFormState.Edit) {
                {
                    state.categories.find { it.id == form.initial.id }?.let { viewModel.removeCategory(it) }
                    categoryForm = null
                }
            } else {
                null
            },
        )
    }

    movingQuestion?.let { question ->
        CategoryPickerModal(
            questionLabel = question.label,
            categories = state.categories.map { CategoryOption(it.id, it.name, it.icon.ifBlank { "activity" }) },
            currentId = question.categoryId,
            onCancel = { movingQuestion = null },
            onPick = { categoryId ->
                viewModel.setQuestionCategory(question, categoryId)
                movingQuestion = null
            },
        )
    }
}

@Composable
private fun QuestionTypeDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CheckinSurface, RoundedCornerShape(CheckinRadius.lg))
                .padding(CheckinSpacing.xl),
        ) {
            Text("Nueva pregunta", style = CheckinType.heading, modifier = Modifier.padding(bottom = CheckinSpacing.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                QuestionTypeOption(icon = "sliders", label = "Escala", onClick = { onPick("scale") }, modifier = Modifier.weight(1f))
                QuestionTypeOption(icon = "tag", label = "Etiquetas", onClick = { onPick("labels") }, modifier = Modifier.weight(1f))
                QuestionTypeOption(icon = "hash", label = "Numérico", onClick = { onPick("numeric") }, modifier = Modifier.weight(1f))
            }
        }
    }
}

/**
 * Opción del selector de tipo. No usa Tile: su fondo es el mismo que el del
 * diálogo (no se distinguían) y su texto de 16sp partía "Etiquetas" en dos
 * líneas a un tercio de ancho. Aquí, tono elevado con borde y una sola línea.
 */
@Composable
private fun QuestionTypeOption(icon: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PressableScale(onClick = onClick, scaleTo = 0.95f, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.md))
                .border(BorderStroke(1.dp, CheckinBorder), RoundedCornerShape(CheckinRadius.md))
                .padding(vertical = CheckinSpacing.lg, horizontal = CheckinSpacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
        ) {
            AppIcon(icon, size = 20.dp, tint = CheckinText)
            Text(
                label,
                style = CheckinType.label.copy(color = CheckinText),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionRow(
    question: CheckinQuestionEntity,
    presets: List<CheckinPresetEntity>,
    draft: com.distractionapps.checkin.data.repository.DraftAnswer?,
    editing: Boolean,
    lastValue: String?,
    lastAnsweredAt: String?,
    canMove: Boolean,
    onPick: (String) -> Unit,
    onCustom: (String) -> Unit,
    onRemove: () -> Unit,
    onEdit: () -> Unit,
    onMove: () -> Unit,
) {
    var addingText by remember(question.id) { mutableStateOf(false) }
    var customText by remember(question.id) { mutableStateOf("") }
    var numericText by remember(question.id, draft?.value) { mutableStateOf(if (draft?.isPreset == true) draft.value else "") }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var numericFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CheckinSurface, RoundedCornerShape(CheckinRadius.lg))
            .padding(CheckinSpacing.lg),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                if (editing) {
                    Box(
                        modifier = Modifier.size(22.dp).background(CheckinDanger, CircleShape).clickable(onClick = onRemove),
                        contentAlignment = Alignment.Center,
                    ) { AppIcon("minus", size = 13.dp, tint = androidx.compose.ui.graphics.Color.White) }
                }
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        question.label,
                        style = CheckinType.body.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    lastAnsweredLabel(lastAnsweredAt)?.let {
                        Text(it, style = CheckinType.caption.copy(fontSize = 11.sp), modifier = Modifier.padding(top = 2.dp))
                    }
                }
                if (editing) {
                    PressableScale(onClick = onEdit, scaleTo = 0.85f) { AppIcon("edit-2", size = 14.dp, tint = CheckinTextMuted) }
                    if (canMove) PressableScale(onClick = onMove, scaleTo = 0.85f) { AppIcon("folder", size = 14.dp, tint = CheckinTextMuted) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                if (draft != null && !draft.isPreset) {
                    Text("“${draft.value}”", style = CheckinType.label.copy(color = CheckinTextMuted, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                }
            }
        }

        Spacer(Modifier.height(CheckinSpacing.md))

        when (question.scaleType) {
            "numeric" -> when (NumericKind.of(question)) {
                NumericKind.TIME -> TimeAnswer(value = draft?.takeIf { it.isPreset }?.value, lastValue = lastValue, onPick = onPick)
                NumericKind.DATE -> DateAnswer(value = draft?.takeIf { it.isPreset }?.value, lastValue = lastValue, onPick = onPick)
                NumericKind.NUMBER -> Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    StepperButton("−") {
                        val next = "%.2f".format((numericText.toDoubleOrNull() ?: 0.0) - 1).trimEnd('0').trimEnd('.')
                        numericText = next
                        onPick(next)
                    }
                    com.distractionapps.checkin.ui.common.CheckinTextField(
                        value = numericText,
                        onValueChange = { raw ->
                            val clean = raw.replace(',', '.')
                            numericText = clean
                            onPick(clean.trim())
                        },
                        placeholder = "Número",
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                        onSubmit = { focusManager.clearFocus() },
                        modifier = Modifier.width(100.dp).onFocusChanged { numericFocused = it.isFocused },
                    )
                    StepperButton("+") {
                        val next = "%.2f".format((numericText.toDoubleOrNull() ?: 0.0) + 1).trimEnd('0').trimEnd('.')
                        numericText = next
                        onPick(next)
                    }
                    if (numericFocused) {
                        PressableScale(onClick = { focusManager.clearFocus() }, scaleTo = 0.9f) {
                            Box(
                                modifier = Modifier.height(40.dp).background(CheckinInvert, RoundedCornerShape(CheckinRadius.pill)).padding(horizontal = CheckinSpacing.lg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("OK", style = CheckinType.label.copy(color = CheckinInvertText, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                            }
                        }
                    }
                }
                if (lastValue != null && numericText.isBlank()) {
                    PressableScale(onClick = { numericText = lastValue; onPick(lastValue) }, scaleTo = 0.9f, modifier = Modifier.padding(top = CheckinSpacing.md)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            AppIcon("rotate-ccw", size = 12.dp, tint = CheckinTextMuted)
                            Text("Usar último: $lastValue", style = CheckinType.label.copy(color = CheckinTextMuted))
                        }
                    }
                }
                }
            }
            "scale" -> {
                val selected = if (draft?.isPreset == true) draft.value.toIntOrNull() else null
                ScaleInput(
                    steps = question.scaleSteps ?: 5,
                    selected = selected,
                    onSelect = { step -> onPick(step?.toString() ?: "") },
                    minLabel = question.scaleMinLabel ?: "",
                    maxLabel = question.scaleMaxLabel ?: "",
                )
            }
            else -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    presets.forEachIndexed { index, preset ->
                        val color = preset.color?.let { runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
                            ?: AutoLabelColors[index % AutoLabelColors.size]
                        LabelChip(
                            label = preset.label,
                            color = color,
                            selected = draft?.isPreset == true && draft.value == preset.value,
                            onClick = { onPick(if (draft?.isPreset == true && draft.value == preset.value) "" else preset.value) },
                        )
                    }
                    PressableScale(onClick = { addingText = !addingText }, scaleTo = 0.92f) {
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
                if (addingText) {
                    com.distractionapps.checkin.ui.common.CheckinTextField(
                        value = customText,
                        onValueChange = { customText = it },
                        placeholder = "Respuesta libre",
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                        onSubmit = {
                            if (customText.isNotBlank()) {
                                onCustom(customText.trim())
                                customText = ""
                                addingText = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm),
                    )
                }
            }
        }

    }
}

/** Respuesta de hora: una pastilla que abre el reloj; guarda "HH:mm". */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TimeAnswer(value: String?, lastValue: String?, onPick: (String) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val current = value?.takeIf { it.isNotBlank() }
    PickerAnswer(icon = "clock", text = current ?: "Elegir hora", filled = current != null, onOpen = { picking = true }, onClear = { onPick("") })
    UseLastValue(show = current == null, lastValue = lastValue, display = lastValue, onPick = onPick)
    if (picking) {
        val (h, m) = (current ?: lastValue)?.split(":")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 2 }
            ?.let { it[0] to it[1] } ?: (java.time.LocalTime.now().hour to java.time.LocalTime.now().minute)
        val state = androidx.compose.material3.rememberTimePickerState(initialHour = h, initialMinute = m, is24Hour = true)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    onPick("%02d:%02d".format(state.hour, state.minute))
                    picking = false
                }) { Text("Aceptar") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { picking = false }) { Text("Cancelar") } },
            text = { androidx.compose.material3.TimePicker(state = state) },
        )
    }
}

/** Respuesta de día: una pastilla que abre el calendario; guarda "yyyy-MM-dd". */
@Composable
private fun DateAnswer(value: String?, lastValue: String?, onPick: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val current = value?.takeIf { it.isNotBlank() }
    fun open() {
        val initial = (current ?: lastValue)?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() } ?: java.time.LocalDate.now()
        android.app.DatePickerDialog(
            context,
            { _, y, mo, d -> onPick("%04d-%02d-%02d".format(y, mo + 1, d)) },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth,
        ).show()
    }
    PickerAnswer(icon = "calendar", text = current?.let(::dayLabel) ?: "Elegir día", filled = current != null, onOpen = ::open, onClear = { onPick("") })
    UseLastValue(show = current == null, lastValue = lastValue, display = lastValue?.let(::dayLabel), onPick = onPick)
}

/** "2026-11-26" → "jue 26 nov 2026"; si no es una fecha, tal cual. */
private fun dayLabel(value: String): String =
    runCatching {
        java.time.LocalDate.parse(value).format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.forLanguageTag("es")))
    }.getOrDefault(value)

@Composable
private fun PickerAnswer(icon: String, text: String, filled: Boolean, onOpen: () -> Unit, onClear: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
        PressableScale(onClick = onOpen, scaleTo = 0.95f) {
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .background(if (filled) CheckinInvert else CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.pill))
                    .padding(horizontal = CheckinSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            ) {
                AppIcon(icon, size = 16.dp, tint = if (filled) CheckinInvertText else CheckinTextMuted)
                Text(
                    text,
                    style = CheckinType.body.copy(
                        color = if (filled) CheckinInvertText else CheckinTextMuted,
                        fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                )
            }
        }
        if (filled) {
            PressableScale(onClick = onClear, scaleTo = 0.85f) { AppIcon("x", size = 16.dp, tint = CheckinTextMuted) }
        }
    }
}

@Composable
private fun UseLastValue(show: Boolean, lastValue: String?, display: String?, onPick: (String) -> Unit) {
    if (!show || lastValue == null) return
    PressableScale(onClick = { onPick(lastValue) }, scaleTo = 0.9f, modifier = Modifier.padding(top = CheckinSpacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AppIcon("rotate-ccw", size = 12.dp, tint = CheckinTextMuted)
            Text("Usar último: ${display ?: lastValue}", style = CheckinType.label.copy(color = CheckinTextMuted))
        }
    }
}

@Composable
private fun StepperButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(CheckinSurfaceElevated, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = CheckinType.body.copy(color = CheckinText))
    }
}

/** "2026-11-25T17:20:…" → "Última: hoy, 17:20" / "Última: ayer, 21:04" / "Última: 3 nov". */
private fun lastAnsweredLabel(iso: String?): String? {
    val at = iso?.let { runCatching { java.time.LocalDateTime.parse(it.take(19)) }.getOrNull() } ?: return null
    val today = java.time.LocalDate.now()
    val time = "%02d:%02d".format(at.hour, at.minute)
    val day = when (at.toLocalDate()) {
        today -> "hoy, $time"
        today.minusDays(1) -> "ayer, $time"
        else -> at.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es")))
    }
    return "Última: $day"
}

/**
 * Guardar el check-in: disco + la hora actual. La hora es todo el texto que
 * hace falta: dice "esto queda guardado a las 17:32".
 */
@Composable
private fun SaveNowButton(time: String, onClick: () -> Unit) {
    PressableScale(onClick = onClick, scaleTo = 0.94f) {
        Row(
            modifier = Modifier
                .height(56.dp)
                .background(CheckinInvert, RoundedCornerShape(CheckinRadius.pill))
                .padding(start = CheckinSpacing.lg, end = CheckinSpacing.xl),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
        ) {
            AppIcon("save", size = 20.dp, tint = CheckinInvertText)
            Text(time, style = CheckinType.body.copy(color = CheckinInvertText, fontSize = 18.sp, fontWeight = FontWeight.Bold))
        }
    }
}
