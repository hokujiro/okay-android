package com.distractionapps.checkin.ui.projects

import androidx.compose.ui.text.font.FontWeight
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.common.floatingFabPadding
import com.distractionapps.checkin.ui.common.MiniFab
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.distractionapps.checkin.ui.theme.CheckinPartial
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.SideDrawer
import com.distractionapps.checkin.ui.common.SymbolField
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinDone
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import com.distractionapps.checkin.ui.theme.QuickLabelColors
import com.distractionapps.checkin.ui.theme.ProjectColors
import com.distractionapps.checkin.ui.theme.projectSwatch
import com.distractionapps.checkin.ui.theme.projectTint
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val MAX_PROJECT_NAME = 24

/** Spec (NamePromptModal withSymbol/withColor): nombre + icono + color para un proyecto. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectCreateDialog(
    title: String,
    initialName: String = "",
    initialIcon: String = "",
    initialColor: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, icon: String, color: String?) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var icon by remember { mutableStateOf(initialIcon) }
    var color by remember { mutableStateOf(initialColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md)) {
                // Un nombre de proyecto cabe siempre en una línea (en el campo, en los chips y en
                // la cabecera): a partir de MAX_PROJECT_NAME no se escribe más, y la cuenta avisa.
                Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.xs)) {
                    CheckinTextField(
                        value = name,
                        onValueChange = { name = it.take(MAX_PROJECT_NAME) },
                        placeholder = "Nombre",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "${name.length}/$MAX_PROJECT_NAME",
                        style = com.distractionapps.checkin.ui.theme.CheckinType.caption.copy(
                            color = if (name.length >= MAX_PROJECT_NAME) CheckinText else CheckinTextMuted,
                        ),
                        modifier = Modifier.align(Alignment.End),
                    )
                }

                SymbolField(value = icon, onChange = { icon = it })

                Text("Color", style = com.distractionapps.checkin.ui.theme.CheckinType.caption.copy(color = CheckinTextMuted))
                // Ocho círculos no caben en una fila del diálogo: antes el último se aplastaba.
                // Ahora bajan a la línea siguiente.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                ) {
                    PressableScale(onClick = { color = null }, scaleTo = 0.9f) {
                        Box(
                            modifier = Modifier
                                .height(28.dp).width(28.dp)
                                .background(CheckinSurface, CircleShape)
                                .then(if (color == null) Modifier.border(2.dp, CheckinText, CircleShape) else Modifier),
                        )
                    }
                    ProjectColors.forEach { hex ->
                        val selected = color.equals(hex, ignoreCase = true)
                        PressableScale(onClick = { color = hex }, scaleTo = 0.9f) {
                            Box(
                                modifier = Modifier
                                    .height(28.dp).width(28.dp)
                                    .background(projectSwatch(hex), CircleShape)
                                    .then(if (selected) Modifier.border(2.dp, CheckinText, CircleShape) else Modifier),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name, icon, color) }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Spec (ProjectsPane.tsx "¿En qué proyecto?"): elige el proyecto antes de abrir el editor de tarea. */
@Composable
fun ProjectPickerDialog(projects: List<ProjectEntity>, onDismiss: () -> Unit, onPick: (ProjectEntity) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿En qué proyecto?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.xs)) {
                projects.forEach { project ->
                    PressableScale(onClick = { onPick(project) }, scaleTo = 0.98f) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.sm),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
                        ) {
                            AppIcon(project.icon.ifBlank { "folder" }, size = 16.dp, tint = CheckinTextMuted)
                            Text(project.name, style = com.distractionapps.checkin.ui.theme.CheckinType.body.copy(color = CheckinText))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/**
 * Spec (BacklogDrawer.tsx): backlog de todos los proyectos en una lista
 * plana, en un panel que entra desde la izquierda (SideDrawer) — no un
 * diálogo central — con deslizar → para mandar a to-do y ← para eliminar,
 * además del botón de flecha para lo mismo sin gesto.
 */
@Composable
fun GlobalBacklogDrawer(
    visible: Boolean,
    items: List<TodoEntity>,
    projectsById: Map<String, ProjectEntity>,
    onClose: () -> Unit,
    onAddTask: () -> Unit,
    onOpenItem: (TodoEntity) -> Unit,
    onPromote: (TodoEntity) -> Unit,
    onDelete: (TodoEntity) -> Unit,
    forceUnmounted: Boolean = false,
    drag: BacklogDragState? = null,
    onDragEnd: () -> Unit = {},
) {
    // Agrupado por proyecto o en una sola lista por fecha de creación.
    var byProject by rememberSaveable { mutableStateOf(false) }
    SideDrawer(
        visible = visible,
        title = "Backlog",
        icon = "inbox",
        count = items.size,
        onClose = onClose,
        forceUnmounted = forceUnmounted,
        hidden = drag?.todo != null,
        floating = {
            // Botón de ordenar con pinta de ordenar: el icono de orden y el orden actual escrito.
            // Tocarlo cambia al otro. Blanco: sobre el velo del panel el gris no se distinguía.
            PressableScale(onClick = { byProject = !byProject }, scaleTo = 0.92f, modifier = Modifier.padding(bottom = SortButtonLift).floatingFabPadding()) {
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .background(CheckinInvert, RoundedCornerShape(CheckinRadius.pill))
                        .padding(horizontal = CheckinSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                ) {
                    AppIcon("mci:sort", size = 18.dp, tint = CheckinInvertText)
                    AnimatedContent(
                        targetState = byProject,
                        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                        label = "backlogSort",
                    ) { grouped ->
                        Text(
                            if (grouped) "Proyecto" else "Fecha",
                            style = CheckinType.label.copy(color = CheckinInvertText, fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
            PressableScale(onClick = onAddTask, scaleTo = 0.97f, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CheckinBorder, RoundedCornerShape(CheckinRadius.sm))
                        .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                ) {
                    AppIcon("plus", size = 16.dp, tint = CheckinText)
                    Text("Añadir tarea", style = CheckinType.body.copy(color = CheckinText))
                }
            }
            if (items.isNotEmpty()) {
                Text(
                    "Desliza → a To-do · ← eliminar · mantén pulsado y arrastra a una columna",
                    style = CheckinType.caption.copy(color = CheckinTextMuted, fontSize = 11.sp),
                )
            }
            @Composable
            fun BacklogItem(todo: TodoEntity) {
                val project = projectsById[todo.projectId]
                TaskSwipeRow(
                    title = todo.title,
                    icon = project?.icon?.ifBlank { "folder" } ?: "folder",
                    tint = projectTint(project?.color),
                    onOpen = { onOpenItem(todo) },
                    onPromote = { onPromote(todo) },
                    onDelete = { onDelete(todo) },
                    onLift = drag?.let { d -> { pointer -> d.start(todo, pointer) } },
                    onLiftMove = { drag?.move(it) },
                    onLiftEnd = onDragEnd,
                )
            }
            // Lo más nuevo arriba; las tareas de antes de guardar la fecha de creación, por su última edición.
            val byDate = items.sortedByDescending { it.createdAt ?: it.updatedAt }
            if (byProject) {
                byDate.groupBy { it.projectId }
                    .toList()
                    .sortedBy { (id, _) -> projectsById[id]?.sortOrder ?: Int.MAX_VALUE }
                    .forEach { (id, todos) ->
                        val project = projectsById[id]
                        Row(
                            modifier = Modifier.padding(top = CheckinSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AppIcon(project?.icon?.ifBlank { "folder" } ?: "folder", size = 13.dp, tint = CheckinTextMuted)
                            Text(
                                (project?.name ?: "Sin proyecto").uppercase(),
                                style = CheckinType.caption.copy(fontSize = 11.sp, letterSpacing = 0.8.sp, color = CheckinTextMuted),
                                modifier = Modifier.weight(1f),
                            )
                            Text(todos.size.toString(), style = CheckinType.mono.copy(fontSize = 11.sp, color = CheckinTextMuted))
                        }
                        todos.forEach { BacklogItem(it) }
                    }
            } else {
                // La fecha en que se metió cada tarea, encima; las del mismo día comparten título.
                byDate.groupBy { (it.createdAt ?: it.updatedAt).take(10) }.forEach { (day, todos) ->
                    Text(
                        backlogDayLabel(day),
                        style = CheckinType.caption.copy(fontSize = 11.sp, letterSpacing = 0.8.sp, color = CheckinTextMuted),
                        modifier = Modifier.padding(top = CheckinSpacing.sm),
                    )
                    todos.forEach { BacklogItem(it) }
                }
            }
            // Lo que el botón de ordenar sube por encima del hueco normal de los flotantes.
            Spacer(Modifier.height(SortButtonLift))
        }
    }
}

private val SortButtonLift = 48.dp

private const val SWIPE_COMMIT = 0.35f

/**
 * Una tarjeta que se puede arrastrar lateralmente (→ onPromote, ← onDelete;
 * sin callback, ese lado no se mueve), igual que BacklogDrawer.tsx
 * (SwipeRow). Se usa en el backlog y en la columna ampliada del tablero. En el
 * backlog, además, se puede mantener pulsado para soltarla en una
 * columna del tablero, DESVIACIÓN DOCUMENTADA del original (que no lo
 * tenía: ahí el backlog nunca convive con el tablero en pantalla). El
 * backlog vive en su propia ventana (Dialog, ver SideDrawer) y el gesto
 * pertenece a esa ventana hasta que se levanta el dedo, así que el drawer
 * no se cierra: se vuelve invisible (deja ver el tablero de debajo) y esta
 * fila sigue el dedo y publica su posición en pantalla en BacklogDragState,
 * que el tablero usa para pintar la tarjeta y elegir la columna.
 */
@Composable
internal fun TaskSwipeRow(
    title: String,
    icon: String?,
    large: Boolean = false,
    tint: Color? = null,
    onOpen: () -> Unit,
    onPromote: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onLift: ((pointerOnScreen: Offset) -> Unit)? = null,
    onLiftMove: (pointerOnScreen: Offset) -> Unit = {},
    onLiftEnd: () -> Unit = {},
) {
    val offsetX = remember { Animatable(0f) }
    var rowWidthPx by remember { mutableFloatStateOf(1f) }
    var rowCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Una vez levantada, el swipe lateral deja pasar los movimientos sin consumirlos.
    var lifted by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val direction = if (offsetX.value > 2f) 1 else if (offsetX.value < -2f) -1 else 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowWidthPx = it.size.width.toFloat().coerceAtLeast(1f) },
    ) {
        if (direction != 0) {
            // matchParentSize, no fillMaxSize: dentro de una lista con scroll vertical el alto
            // máximo es infinito y fillMaxSize se quedaba en el alto del icono (una franja fina).
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(if (direction == 1) CheckinDone else CheckinDanger, RoundedCornerShape(CheckinRadius.sm))
                    .padding(horizontal = CheckinSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (direction == 1) Arrangement.Start else Arrangement.End,
            ) {
                AppIcon(if (direction == 1) "arrow-right" else "trash-2", size = 15.dp, tint = CheckinSurface)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .then(
                    // En la columna abierta la lista va sobre el mismo gris que las tarjetas:
                    // tono elevado, borde y sombra para que cada tarea se vea por separado.
                    if (large) {
                        Modifier
                            .shadow(4.dp, RoundedCornerShape(CheckinRadius.sm))
                            .background(tint ?: CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.sm))
                            .border(1.dp, CheckinPartial.copy(alpha = 0.5f), RoundedCornerShape(CheckinRadius.sm))
                    } else {
                        Modifier.background(tint ?: CheckinSurface, RoundedCornerShape(CheckinRadius.sm))
                    },
                )
                .onGloballyPositioned { rowCoords = it }
                .then(
                    if (onLift == null) Modifier else Modifier.pointerInput(Unit) {
                        fun toScreen(local: Offset) = rowCoords?.localToScreen(local) ?: local
                        detectDragGesturesAfterLongPress(
                            onDragStart = { local ->
                                lifted = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLift(toScreen(local))
                            },
                            onDrag = { change, _ -> change.consume(); onLiftMove(toScreen(change.position)) },
                            onDragEnd = { lifted = false; onLiftEnd() },
                            onDragCancel = { lifted = false; onLiftEnd() },
                        )
                    },
                )
                .pointerInput(Unit) {
                    // detectHorizontalDragGestures + clickable por separado no es fiable aquí:
                    // los dos compitiendo por los mismos eventos hacía que el swipe casi nunca
                    // se reconociera. Igual que DraggableTaskCard (KanbanBoard.kt): un único
                    // pointerInput con dos detectores corriendo a la vez sobre el mismo stream.
                    // UNDISPATCHED: el bloque arranca con el primer evento; con un `launch` normal
                    // los detectores aún no escuchan cuando llega ese DOWN y el primer toque se pierde.
                    coroutineScope {
                        launch(start = CoroutineStart.UNDISPATCHED) { detectTapGestures(onTap = { onOpen() }) }
                        launch(start = CoroutineStart.UNDISPATCHED) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (lifted) return@detectHorizontalDragGestures
                                    val commit = kotlin.math.abs(offsetX.value) > rowWidthPx * SWIPE_COMMIT
                                    scope.launch {
                                        if (commit) {
                                            val target = if (offsetX.value > 0) rowWidthPx else -rowWidthPx
                                            offsetX.animateTo(target, tween(160))
                                            if (target > 0) onPromote?.invoke() else onDelete?.invoke()
                                            offsetX.snapTo(0f)
                                        } else {
                                            offsetX.animateTo(0f, tween(160))
                                        }
                                    }
                                },
                                onDragCancel = { scope.launch { offsetX.animateTo(0f, tween(160)) } },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (lifted) return@detectHorizontalDragGestures
                                    change.consume()
                                    val min = if (onDelete != null) -rowWidthPx else 0f
                                    val max = if (onPromote != null) rowWidthPx else 0f
                                    scope.launch { offsetX.snapTo((offsetX.value + dragAmount).coerceIn(min, max)) }
                                },
                            )
                        }
                    }
                }
                .padding(horizontal = CheckinSpacing.md, vertical = if (large) CheckinSpacing.md else CheckinSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
        ) {
            if (icon != null) AppIcon(icon, size = 13.dp, tint = CheckinTextMuted)
            Text(title, style = if (large) TaskTitleStyle else CheckinType.caption.copy(color = CheckinText), modifier = Modifier.weight(1f), maxLines = 2)
            if (onPromote != null) {
                PressableScale(onClick = onPromote, scaleTo = 0.9f) { AppIcon("arrow-right-circle", size = 16.dp, tint = CheckinTextMuted) }
            }
        }
    }
}

/**
 * Spec (TodoCardModal.tsx): crear una tarea con título + etiquetas
 * seleccionables del proyecto, con creación de etiqueta nueva in situ. El
 * proyecto ya está decidido antes de abrir este diálogo (ProjectPickerDialog
 * resuelve eso), así que aquí solo se piden título y etiquetas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodoCreateDialog(
    title: String,
    labels: List<ProjectLabelEntity>,
    onDismiss: () -> Unit,
    onCreateLabel: suspend (name: String, color: String) -> String,
    onConfirm: (taskTitle: String, labelIds: List<String>, dueDate: String?) -> Unit,
    // Si llega (desde el calendario), la tarea nace con ese día y se puede cambiar o quitar aquí.
    initialDueDate: String? = null,
) {
    var taskTitle by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(initialDueDate) }
    var selectedLabelIds by remember { mutableStateOf(listOf<String>()) }
    var showCreator by remember { mutableStateOf(false) }
    var newLabelName by remember { mutableStateOf("") }
    var newLabelColor by remember { mutableStateOf(QuickLabelColors.first()) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md)) {
                // Un título largo baja de línea en vez de irse en una sola fila infinita. Sigue
                // siendo un título: Intro no mete saltos (se quitan), y el teclado enseña "Hecho".
                CheckinTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it.replace("\n", " ") },
                    placeholder = "Título",
                    singleLine = false,
                    imeAction = ImeAction.Done,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (initialDueDate != null) DueDatePill(dueDate = dueDate, onChange = { dueDate = it })

                Text("Etiquetas", style = CheckinType.caption.copy(color = CheckinTextMuted))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
                ) {
                    if (labels.isEmpty() && !showCreator) {
                        Box(modifier = Modifier.height(28.dp), contentAlignment = Alignment.CenterStart) {
                            Text("Todavía no hay etiquetas en este proyecto.", style = CheckinType.caption.copy(color = CheckinTextMuted))
                        }
                    }
                    labels.forEach { label ->
                        val selected = label.id in selectedLabelIds
                        val color = runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(label.color)) }.getOrDefault(CheckinSurface)
                        PressableScale(onClick = { selectedLabelIds = if (selected) selectedLabelIds - label.id else selectedLabelIds + label.id }, scaleTo = 0.95f) {
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .background(color.copy(alpha = if (selected) 1f else 0.35f), RoundedCornerShape(CheckinRadius.pill))
                                    .padding(horizontal = CheckinSpacing.md),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label.name, style = CheckinType.caption.copy(color = androidx.compose.ui.graphics.Color(0xFF0A0A0A)))
                            }
                        }
                    }
                    PressableScale(onClick = { showCreator = !showCreator }, scaleTo = 0.9f) {
                        Box(
                            modifier = Modifier
                                .height(28.dp).width(28.dp)
                                .border(1.dp, CheckinTextMuted, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Text("+", style = CheckinType.body.copy(color = CheckinTextMuted)) }
                    }
                }

                if (showCreator) {
                    Column(
                        modifier = Modifier
                            .border(1.dp, com.distractionapps.checkin.ui.theme.CheckinBorder, RoundedCornerShape(CheckinRadius.md))
                            .padding(CheckinSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
                    ) {
                        CheckinTextField(value = newLabelName, onValueChange = { newLabelName = it }, placeholder = "Nueva etiqueta", modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                            QuickLabelColors.forEach { swatch ->
                                PressableScale(onClick = { newLabelColor = swatch }, scaleTo = 0.9f) {
                                    Box(
                                        modifier = Modifier
                                            .height(24.dp).width(24.dp)
                                            .background(swatch, CircleShape)
                                            .then(if (swatch == newLabelColor) Modifier.border(2.dp, CheckinText, CircleShape) else Modifier),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (taskTitle.isBlank()) return@TextButton
                val finalTitle = taskTitle.trim()
                if (showCreator && newLabelName.isNotBlank()) {
                    val hex = String.format("#%06X", 0xFFFFFF and newLabelColor.toArgb())
                    scope.launch {
                        val newId = onCreateLabel(newLabelName.trim(), hex)
                        onConfirm(finalTitle, if (newId.isNotBlank()) selectedLabelIds + newId else selectedLabelIds, dueDate)
                    }
                } else {
                    onConfirm(finalTitle, selectedLabelIds, dueDate)
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** "2026-11-26" → "HOY" / "AYER" / "LUN 24 NOV" (y el año si no es este). */
private fun backlogDayLabel(day: String): String {
    val date = runCatching { java.time.LocalDate.parse(day) }.getOrNull() ?: return day.uppercase()
    val today = java.time.LocalDate.now()
    val es = java.util.Locale.forLanguageTag("es")
    return when (date) {
        today -> "HOY"
        today.minusDays(1) -> "AYER"
        else -> java.time.format.DateTimeFormatter.ofPattern(if (date.year == today.year) "EEE d MMM" else "EEE d MMM yyyy", es)
            .format(date).replace(".", "").uppercase()
    }
}
