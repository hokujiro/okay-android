package com.distractionapps.checkin.ui.projects

import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.foundation.layout.BoxWithConstraints
import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import com.distractionapps.checkin.ui.common.NamePromptDialog
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.domain.projects.ProjectColumn
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.dashedBorder
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinBg
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import com.distractionapps.checkin.ui.theme.projectTint
import java.util.Calendar
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val TARGET_DUE = "due"
private const val TARGET_BACKLOG = "backlog"
private const val TARGET_DELETE = "delete"

// Título de una tarea en tarjetas y listas: algo más pequeño que el cuerpo y en
// peso medio, para que las tarjetas se lean como etiquetas y no como párrafos.
internal val TaskTitleStyle = CheckinType.body.copy(color = CheckinText, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp, letterSpacing = 0.1.sp)

// Alto mínimo de una columna del tablero respecto a su ancho.
private const val COLUMN_MIN_ASPECT = 0.85f

/**
 * Arrastre de una tarjeta desde el backlog (que vive en otra ventana, el
 * Dialog de SideDrawer) hasta una columna del tablero. El gesto lo sigue
 * BacklogSwipeRow dentro de su ventana y publica aquí la posición del dedo
 * en coordenadas de pantalla; el tablero pinta la tarjeta flotante y decide
 * la columna con esa misma posición. Antes esto usaba el drag-and-drop
 * nativo de Android, pero al cerrar la ventana de origen a mitad de gesto
 * el sistema dejaba de seguir el dedo (la sombra se quedaba clavada sobre
 * la primera columna y el drop nunca llegaba).
 */
@Stable
class BacklogDragState {
    var todo by mutableStateOf<TodoEntity?>(null)
        private set
    var pointerOnScreen by mutableStateOf(Offset.Zero)
        private set

    /** Lo rellena el tablero visible: columna bajo un punto de pantalla. */
    internal var columnAt: ((Offset) -> String?)? = null

    fun start(todo: TodoEntity, pointerOnScreen: Offset) {
        this.todo = todo
        this.pointerOnScreen = pointerOnScreen
    }

    fun move(pointerOnScreen: Offset) {
        this.pointerOnScreen = pointerOnScreen
    }

    /** Termina el arrastre y devuelve la tarea y la columna donde se soltó (si había una). */
    fun end(): Pair<TodoEntity, String>? {
        val dragged = todo ?: return null
        val column = columnAt?.invoke(pointerOnScreen)
        todo = null
        return column?.let { dragged to it }
    }
}

/** Posiciones (en coordenadas raíz) que el arrastre consulta; ver el comentario en ProjectKanbanBoard. */
private class BoardGeometry {
    var containerOrigin = Offset.Zero
    var rootOnScreen = Offset.Zero
    val columnRects = mutableMapOf<String, Rect>()
    val targetRects = mutableMapOf<String, Rect>()
}

/** Gestión de las listas de un tablero (solo en tableros de un proyecto, no en "Todos"). */
class ColumnActions(
    val onAdd: (name: String) -> Unit,
    val onRename: (columnId: String, name: String) -> Unit,
    val onMove: (columnId: String, delta: Int) -> Unit,
    val onDelete: (columnId: String) -> Unit,
)

/**
 * Spec (KanbanMobileBoard.tsx): pared tipo masonry — 2 listas por fila, cada
 * tarjeta nueva va al lado más corto — con arrastre real (mantener pulsado)
 * para mover tarjetas entre listas, más una barra de destinos (asignar
 * día / al backlog / eliminar) anclada abajo mientras se arrastra, igual
 * que el original. DESVIACIÓN DOCUMENTADA frente al original: sin
 * auto-scroll al arrastrar cerca del borde, sin reordenar listas
 * arrastrando su título (ahí no hay affordance todavía), y "asignar día"
 * usa el DatePickerDialog nativo de Android en vez del calendario propio.
 */
@Composable
fun ProjectKanbanBoard(
    columns: List<ProjectColumn>,
    tasksByColumn: (String) -> List<TodoEntity>,
    onTaskClick: (TodoEntity) -> Unit,
    onAddTask: ((columnId: String) -> Unit)?,
    onMoveTask: (todoId: String, columnId: String) -> Unit,
    modifier: Modifier = Modifier,
    onSendToBacklog: ((TodoEntity) -> Unit)? = null,
    onDeleteTask: ((TodoEntity) -> Unit)? = null,
    onScheduleTask: ((TodoEntity, String) -> Unit)? = null,
    backlogDrag: BacklogDragState? = null,
    // Columna siguiente para "deslizar →" en la lista de una columna. Por defecto la
    // siguiente de `columns`; el tablero combinado la pide por proyecto.
    nextColumnOf: ((TodoEntity) -> ProjectColumn?)? = null,
    // Con esto, mantener pulsada una lista entra en "ordenar listas" y aparece "Nueva lista".
    columnActions: ColumnActions? = null,
    // Solo en el tablero combinado: el proyecto de cada tarea, cuyo icono y color lleva la tarjeta.
    projectOf: ((TodoEntity) -> ProjectEntity?)? = null,
) {
    var openColumnId by remember { mutableStateOf<String?>(null) }
    var arranging by remember { mutableStateOf(false) }
    var addingColumn by remember { mutableStateOf(false) }
    var renamingColumn by remember { mutableStateOf<ProjectColumn?>(null) }
    fun nextInBoard(columnId: String) = columns.indexOfFirst { it.id == columnId }.takeIf { it >= 0 }?.let { columns.getOrNull(it + 1) }
    // Geometría del tablero (dónde está cada lista y cada destino). NO es estado de Compose:
    // solo se lee al arrastrar, y como estado se reescribía en cada fotograma mientras la
    // pantalla se deslizaba (cambia la posición en pantalla), recomponiendo todo el tablero.
    val geometry = remember { BoardGeometry() }
    var dragState by remember { mutableStateOf<KanbanDragState?>(null) }
    var hoveredColumnId by remember { mutableStateOf<String?>(null) }
    var hoveredTargetId by remember { mutableStateOf<String?>(null) }
    var pendingSchedule by remember { mutableStateOf<TodoEntity?>(null) }
    val density = LocalDensity.current
    val context = LocalContext.current
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val openColumn = columns.find { it.id == openColumnId }
    BackHandler(enabled = openColumn != null) { openColumnId = null }

    fun advance(todo: TodoEntity) {
        val next = (if (nextColumnOf != null) nextColumnOf(todo) else nextInBoard(todo.columnId)) ?: return
        val from = todo.columnId
        onMoveTask(todo.id, next.id)
        scope.launch {
            snackbarHost.currentSnackbarData?.dismiss()
            val result = snackbarHost.showSnackbar("«${todo.title}» movida a ${next.name}", actionLabel = "Deshacer", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) onMoveTask(todo.id, from)
        }
    }

    fun columnAtRoot(point: Offset) = geometry.columnRects.entries.find { it.value.contains(point) }?.key

    if (backlogDrag != null) {
        DisposableEffect(backlogDrag) {
            val lookup: (Offset) -> String? = { screen -> columnAtRoot(screen - geometry.rootOnScreen) }
            backlogDrag.columnAt = lookup
            // Con varios tableros en un pager, el que sale no debe borrar el del que entra.
            onDispose { if (backlogDrag.columnAt === lookup) backlogDrag.columnAt = null }
        }
    }
    val backlogDragged = backlogDrag?.todo
    val backlogPointer = backlogDragged?.let { backlogDrag.pointerOnScreen - geometry.rootOnScreen }
    val backlogHoveredColumnId = backlogPointer?.let { columnAtRoot(it) }

    fun updateHover(point: Offset) {
        val target = geometry.targetRects.entries.find { it.value.contains(point) }?.key
        if (target != null) {
            hoveredTargetId = target
            hoveredColumnId = null
        } else {
            hoveredTargetId = null
            hoveredColumnId = columnAtRoot(point)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned {
                geometry.containerOrigin = it.positionInRoot()
                geometry.rootOnScreen = it.positionOnScreen() - geometry.containerOrigin
            },
    ) {
        if (openColumn != null) {
            ExpandedColumn(
                column = openColumn,
                tasks = tasksByColumn(openColumn.id),
                nextColumnName = nextInBoard(openColumn.id)?.name,
                onCollapse = { openColumnId = null },
                onTaskClick = onTaskClick,
                onAdvance = if (nextInBoard(openColumn.id) != null) ::advance else null,
                onDelete = onDeleteTask,
                onAddTask = onAddTask?.let { callback -> { callback(openColumn.id) } },
                projectOf = projectOf,
            )
        } else BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Cerradas, las columnas no pasan de lo que cabe en pantalla (dos por fila): el resto
        // de tareas se ve abriéndolas, no haciendo scroll. Con muchas listas manda el alto mínimo.
        val rows = (columns.size + 1) / 2
        val columnMaxHeight = ((maxHeight - BoardBottomReserve - CheckinSpacing.sm * (rows - 1)) / rows.coerceAtLeast(1))
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            if (arranging) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                    Text("Ordenar listas · toca el nombre para cambiarlo", style = CheckinType.caption, modifier = Modifier.weight(1f))
                    PressableScale(onClick = { arranging = false }, scaleTo = 0.9f) {
                        Text("Listo", style = CheckinType.label.copy(color = CheckinText))
                    }
                }
            }
            MasonryRow(gap = CheckinSpacing.sm, modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.xl)) {
                columns.forEachIndexed { index, column ->
                    KanbanColumnCard(
                        column = column,
                        maxHeight = columnMaxHeight,
                        arrangeControls = if (arranging && columnActions != null) {
                            ArrangeControls(
                                onMoveLeft = if (index > 0) { { columnActions.onMove(column.id, -1) } } else null,
                                onMoveRight = if (index < columns.lastIndex) { { columnActions.onMove(column.id, 1) } } else null,
                                onRename = { renamingColumn = column },
                                onDelete = if (columns.size > 1) { { columnActions.onDelete(column.id) } } else null,
                            )
                        } else null,
                        onLongPress = if (columnActions != null && !arranging) { { arranging = true } } else null,
                        projectOf = projectOf,
                        tasks = tasksByColumn(column.id),
                        isHovered = hoveredColumnId == column.id || backlogHoveredColumnId == column.id,
                        draggedTaskId = dragState?.todo?.id,
                        onPositioned = { rect -> geometry.columnRects[column.id] = rect },
                        onOpen = {
                            // Las columnas dejan de estar en pantalla: sin esto, un arrastre desde el
                            // backlog podría "caer" en el sitio donde estaban.
                            geometry.columnRects.clear()
                            openColumnId = column.id
                        },
                        onAddTask = onAddTask?.let { callback -> { callback(column.id) } },
                        onTaskDragStart = { todo, center, size ->
                            dragState = KanbanDragState(todo, column.id, size, center, Offset.Zero)
                            hoveredColumnId = column.id
                            hoveredTargetId = null
                        },
                        onTaskDrag = { amount ->
                            val current = dragState ?: return@KanbanColumnCard
                            val updated = current.copy(dragOffset = current.dragOffset + amount)
                            dragState = updated
                            updateHover(updated.originCenter + updated.dragOffset)
                        },
                        onTaskDragEnd = {
                            val drag = dragState
                            if (drag != null) {
                                when (hoveredTargetId) {
                                    TARGET_BACKLOG -> onSendToBacklog?.invoke(drag.todo)
                                    TARGET_DELETE -> onDeleteTask?.invoke(drag.todo)
                                    TARGET_DUE -> if (onScheduleTask != null) pendingSchedule = drag.todo
                                    else -> {
                                        val target = hoveredColumnId
                                        if (target != null && target != drag.fromColumnId) onMoveTask(drag.todo.id, target)
                                    }
                                }
                            }
                            dragState = null
                            hoveredColumnId = null
                            hoveredTargetId = null
                        },
                    )
                }
                if (columnActions != null && !arranging) {
                    NewListTile(onClick = { addingColumn = true })
                }
            }
        }
        }

        dragState?.let {
            DropTargetBar(
                dueVisible = onScheduleTask != null,
                backlogVisible = onSendToBacklog != null,
                deleteVisible = onDeleteTask != null,
                hoveredTargetId = hoveredTargetId,
                onPositioned = { id, rect -> geometry.targetRects[id] = rect },
                modifier = Modifier.align(Alignment.BottomCenter).padding(CheckinSpacing.lg),
            )
        }

        dragState?.let { drag ->
            val topLeft = drag.originCenter + drag.dragOffset - geometry.containerOrigin -
                Offset(drag.size.width / 2, drag.size.height / 2)
            val widthDp: Dp = with(density) { drag.size.width.toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()) }
                    .width(widthDp)
                    .shadow(8.dp, RoundedCornerShape(CheckinRadius.sm)),
            ) {
                TaskCardContent(drag.todo, projectOf?.invoke(drag.todo))
            }
        }

        if (backlogDragged != null && backlogPointer != null) {
            // Mismo ancho que una tarjeta dentro de una columna (columna - padding a cada lado).
            val cardWidthPx = (geometry.columnRects.values.firstOrNull()?.width ?: 0f) -
                with(density) { (CheckinSpacing.md * 2).toPx() }
            val widthDp: Dp = with(density) { cardWidthPx.coerceAtLeast(120.dp.toPx()).toDp() }
            var cardHeight by remember { mutableStateOf(0) }
            val topLeft = backlogPointer - geometry.containerOrigin - Offset(with(density) { widthDp.toPx() } / 2, cardHeight / 2f)
            Box(
                modifier = Modifier
                    .offset { IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()) }
                    .width(widthDp)
                    .onGloballyPositioned { cardHeight = it.size.height }
                    .shadow(8.dp, RoundedCornerShape(CheckinRadius.sm)),
            ) {
                TaskCardContent(backlogDragged, projectOf?.invoke(backlogDragged))
            }
        }

        SnackbarHost(snackbarHost, modifier = Modifier.align(Alignment.BottomStart).padding(end = 64.dp)) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = CheckinSurfaceElevated,
                contentColor = CheckinText,
                actionColor = CheckinAccent,
                shape = RoundedCornerShape(CheckinRadius.sm),
            )
        }
    }

    if (addingColumn && columnActions != null) {
        NamePromptDialog(
            title = "Nueva lista",
            placeholder = "Nombre de la lista",
            onDismiss = { addingColumn = false },
            onConfirm = { name, _, _ -> columnActions.onAdd(name); addingColumn = false },
        )
    }
    renamingColumn?.let { column ->
        if (columnActions != null) {
            NamePromptDialog(
                title = "Renombrar lista",
                initialName = column.name,
                placeholder = "Nombre de la lista",
                onDismiss = { renamingColumn = null },
                onConfirm = { name, _, _ -> columnActions.onRename(column.id, name); renamingColumn = null },
            )
        }
    }

    pendingSchedule?.let { todo ->
        LaunchedEffect(todo.id) {
            val calendar = Calendar.getInstance()
            runCatching {
                val parts = (todo.dueDate ?: "").split("-").map { it.toInt() }
                calendar.set(parts[0], parts[1] - 1, parts[2])
            }
            val dialog = DatePickerDialog(
                context,
                { _, year, month, day ->
                    onScheduleTask?.invoke(todo, String.format("%04d-%02d-%02d", year, month + 1, day))
                    pendingSchedule = null
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH),
            )
            dialog.setOnCancelListener { pendingSchedule = null }
            dialog.show()
        }
    }
}

/** Spec (KanbanMobileBoard.tsx "DropTarget"): barra fija abajo con los sitios donde soltar una tarjeta que no son una lista. */
@Composable
private fun DropTargetBar(
    dueVisible: Boolean,
    backlogVisible: Boolean,
    deleteVisible: Boolean,
    hoveredTargetId: String?,
    onPositioned: (String, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!dueVisible && !backlogVisible && !deleteVisible) return
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
        if (dueVisible) {
            DropTargetBox(TARGET_DUE, "calendar", "Asignar día", hoveredTargetId == TARGET_DUE, danger = false, onPositioned = onPositioned, modifier = Modifier.weight(1f))
        }
        if (backlogVisible) {
            DropTargetBox(TARGET_BACKLOG, "inbox", "Al backlog", hoveredTargetId == TARGET_BACKLOG, danger = false, onPositioned = onPositioned, modifier = Modifier.weight(1f))
        }
        if (deleteVisible) {
            DropTargetBox(TARGET_DELETE, "trash-2", "Eliminar", hoveredTargetId == TARGET_DELETE, danger = true, onPositioned = onPositioned, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DropTargetBox(
    id: String,
    icon: String,
    label: String,
    hovered: Boolean,
    danger: Boolean,
    onPositioned: (String, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (hovered) (if (danger) CheckinDanger else CheckinAccent) else CheckinSurfaceElevated
    val fg = if (hovered) CheckinBg else if (danger) CheckinDanger else CheckinTextMuted
    Column(
        modifier = modifier
            .height(56.dp)
            .onGloballyPositioned { onPositioned(id, it.boundsInRoot()) }
            .background(bg, RoundedCornerShape(CheckinRadius.sm)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppIcon(icon, size = 16.dp, tint = fg)
        Text(label, style = CheckinType.caption.copy(color = fg, fontSize = 10.sp), modifier = Modifier.padding(top = 2.dp))
    }
}

private data class KanbanDragState(
    val todo: TodoEntity,
    val fromColumnId: String,
    val size: Size,
    val originCenter: Offset,
    val dragOffset: Offset,
)

/** Puerto directo del empaquetado masonry de KanbanMobileBoard.tsx: cada tarjeta va al lado más corto. */
@Composable
private fun MasonryRow(gap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val columnWidth = ((constraints.maxWidth - gapPx) / 2).coerceAtLeast(0)
        val childConstraints = Constraints(minWidth = columnWidth, maxWidth = columnWidth)
        val placeables = measurables.map { it.measure(childConstraints) }
        val sideHeights = IntArray(2)
        val positioned = placeables.map { placeable ->
            val side = if (sideHeights[0] <= sideHeights[1]) 0 else 1
            val x = side * (columnWidth + gapPx)
            val y = sideHeights[side]
            sideHeights[side] += placeable.height + gapPx
            Triple(placeable, x, y)
        }
        val totalHeight = (maxOf(sideHeights[0], sideHeights[1]) - gapPx).coerceAtLeast(0)
        layout(constraints.maxWidth, totalHeight) {
            positioned.forEach { (placeable, x, y) -> placeable.placeRelative(x, y) }
        }
    }
}

@Composable
private fun KanbanColumnCard(
    column: ProjectColumn,
    maxHeight: Dp,
    arrangeControls: ArrangeControls?,
    onLongPress: (() -> Unit)?,
    projectOf: ((TodoEntity) -> ProjectEntity?)?,
    tasks: List<TodoEntity>,
    isHovered: Boolean,
    draggedTaskId: String?,
    onPositioned: (Rect) -> Unit,
    onOpen: () -> Unit,
    onAddTask: (() -> Unit)?,
    onTaskDragStart: (TodoEntity, Offset, Size) -> Unit,
    onTaskDrag: (Offset) -> Unit,
    onTaskDragEnd: () -> Unit,
) {
    val empty = tasks.isEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Alto mínimo casi cuadrado; vacías, justo ese alto, para que el hueco se lo lleve el placeholder.
            .layout { measurable, constraints ->
                val minHeight = (constraints.maxWidth * COLUMN_MIN_ASPECT).roundToInt()
                val cap = maxOf(maxHeight.roundToPx(), minHeight)
                val placeable = measurable.measure(
                    if (empty) constraints.copy(minHeight = minHeight, maxHeight = minHeight)
                    else constraints.copy(minHeight = minHeight.coerceAtMost(constraints.maxHeight), maxHeight = cap),
                )
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .onGloballyPositioned { onPositioned(it.boundsInRoot()) }
            .background(if (isHovered) CheckinSurfaceElevated else CheckinSurface, RoundedCornerShape(CheckinRadius.md))
            .then(if (isHovered) Modifier.border(2.dp, CheckinAccent, RoundedCornerShape(CheckinRadius.md)) else Modifier)
            // Las tarjetas (que también abren la columna) consumen su propio tap, así que
            // esto solo salta tocando el título o el hueco de la columna.
            .pointerInput(column.id, arrangeControls != null, onLongPress != null) {
                detectTapGestures(
                    onTap = { if (arrangeControls == null) onOpen() },
                    onLongPress = onLongPress?.let { enter -> { _ -> enter() } },
                )
            }
            .then(if (arrangeControls != null) Modifier.border(1.dp, CheckinTextMuted.copy(alpha = 0.4f), RoundedCornerShape(CheckinRadius.md)) else Modifier)
            .padding(CheckinSpacing.md),
    ) {
        if (arrangeControls != null) {
            ArrangeHeader(column.name, arrangeControls)
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Text(column.name, style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.weight(1f), maxLines = 1)
            if (!empty) {
                Text(
                    tasks.size.toString(),
                    style = CheckinType.caption.copy(color = CheckinTextMuted.copy(alpha = 0.7f), fontSize = 11.sp),
                    modifier = Modifier.padding(end = CheckinSpacing.sm),
                )
            }
            AppIcon("maximize-2", size = 14.dp, tint = CheckinTextMuted.copy(alpha = 0.7f))
        }
        Spacer(Modifier.height(CheckinSpacing.sm))
        if (empty) {
            EmptyColumnSlot(
                highlighted = isHovered,
                onClick = onAddTask ?: onOpen,
                canAdd = onAddTask != null,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        } else {
            FittingTaskList(
                keys = tasks.map { it.id },
                gap = CheckinSpacing.sm,
                modifier = Modifier.weight(1f, fill = false),
                item = { i ->
                    val task = tasks[i]
                    DraggableTaskCard(
                        task = task,
                        project = projectOf?.invoke(task),
                        hidden = task.id == draggedTaskId,
                        // En el tablero una tarjeta solo se mueve (mantener pulsado); tocarla abre su
                        // columna, y el editor y los deslizamientos viven ahí.
                        onClick = onOpen,
                        onDragStart = { center, size -> onTaskDragStart(task, center, size) },
                        onDrag = onTaskDrag,
                        onDragEnd = onTaskDragEnd,
                    )
                },
                more = { hidden ->
                    Text(
                        "+$hidden más",
                        style = CheckinType.caption.copy(color = CheckinTextMuted, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(start = 2.dp),
                    )
                },
            )
        }
    }
}

/** Lo que se deja libre bajo el tablero para que la última fila no quede bajo el botón flotante. */
private val BoardBottomReserve = 16.dp

/**
 * Las tarjetas que caben en el alto que le queda a la columna, y un "+N más" por las demás
 * (que se ven abriéndola). Mide una a una y para antes de la que ya no entraría con la línea
 * del "+N" debajo.
 */
@Composable
private fun FittingTaskList(
    keys: List<String>,
    gap: Dp,
    item: @Composable (Int) -> Unit,
    more: @Composable (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minHeight = 0)
        val gapPx = gap.roundToPx()
        val limit = if (constraints.hasBoundedHeight) constraints.maxHeight else Int.MAX_VALUE
        val moreHeight = subcompose("more-probe") { more(keys.size) }.first().measure(loose).height
        val placed = mutableListOf<Pair<Placeable, Int>>()
        var y = 0
        for ((i, key) in keys.withIndex()) {
            val placeable = subcompose(key) { item(i) }.first().measure(loose)
            val last = i == keys.lastIndex
            val needed = y + placeable.height + if (last) 0 else gapPx + moreHeight
            if (needed > limit) break
            placed += placeable to y
            y += placeable.height + gapPx
        }
        val hidden = keys.size - placed.size
        val morePlaceable = if (hidden > 0) subcompose("more") { more(hidden) }.first().measure(loose) else null
        val height = if (morePlaceable != null) y + morePlaceable.height else (y - gapPx).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            placed.forEach { (placeable, top) -> placeable.place(0, top) }
            morePlaceable?.place(0, y)
        }
    }
}

/**
 * Hueco de una columna sin tareas: un recuadro de trazo discontinuo con un
 * "+" en el centro. Se ilumina con el acento cuando se arrastra una tarjeta
 * encima, que es justo cuando hace falta ver dónde va a caer.
 */
@Composable
private fun EmptyColumnSlot(highlighted: Boolean, onClick: () -> Unit, canAdd: Boolean, modifier: Modifier = Modifier) {
    val stroke = if (highlighted) CheckinAccent else CheckinTextMuted.copy(alpha = 0.3f)
    val content = if (highlighted) CheckinAccent else CheckinTextMuted.copy(alpha = 0.6f)
    PressableScale(onClick = onClick, scaleTo = 0.97f, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .dashedBorder(stroke, CheckinRadius.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppIcon(if (canAdd) "plus" else "inbox", size = 18.dp, tint = content)
            Text(
                if (canAdd) "Añadir" else "Vacía",
                style = CheckinType.caption.copy(color = content, fontSize = 11.sp),
                modifier = Modifier.padding(top = CheckinSpacing.xs),
            )
        }
    }
}

@Composable
private fun DraggableTaskCard(
    task: TodoEntity,
    project: ProjectEntity?,
    hidden: Boolean,
    onClick: () -> Unit,
    onDragStart: (Offset, Size) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
) {
    // Igual que BoardGeometry: solo se lee al empezar a arrastrar, no merece ser estado.
    val bounds = remember { arrayOf(Rect.Zero) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { bounds[0] = it.boundsInRoot() }
            .alpha(if (hidden) 0f else 1f)
            .pointerInput(task.id) {
                // UNDISPATCHED: ver TaskSwipeRow (ProjectDialogs.kt) — sin esto el primer toque se pierde.
                coroutineScope {
                    launch(start = CoroutineStart.UNDISPATCHED) { detectTapGestures(onTap = { onClick() }) }
                    launch(start = CoroutineStart.UNDISPATCHED) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { onDragStart(bounds[0].center, bounds[0].size) },
                            onDrag = { change, amount -> change.consume(); onDrag(amount) },
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragEnd,
                        )
                    }
                }
            },
    ) {
        TaskCardContent(task, project)
    }
}

@Composable
private fun TaskCardContent(task: TodoEntity, project: ProjectEntity? = null) {
    // Como el original (ProjectsPane.tsx): el color del proyecto manda sobre el de la tarjeta.
    val tint = projectTint(project?.color) ?: task.color?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(tint ?: CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.sm))
            .padding(CheckinSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
    ) {
        if (project != null) {
            AppIcon(project.icon.ifBlank { "folder" }, size = 13.dp, tint = CheckinTextMuted, modifier = Modifier.padding(top = 3.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(task.title, style = TaskTitleStyle)
            if (task.dueDate != null) {
                Text(task.dueDate, style = CheckinType.caption.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

/**
 * Una columna ocupando todo el tablero: lista de sus tareas donde tocar abre
 * el editor, deslizar → la pasa a la siguiente columna y ← la elimina.
 */
@Composable
private fun ExpandedColumn(
    column: ProjectColumn,
    tasks: List<TodoEntity>,
    nextColumnName: String?,
    onCollapse: () -> Unit,
    onTaskClick: (TodoEntity) -> Unit,
    onAdvance: ((TodoEntity) -> Unit)?,
    onDelete: ((TodoEntity) -> Unit)?,
    onAddTask: (() -> Unit)?,
    projectOf: ((TodoEntity) -> ProjectEntity?)?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CheckinSurface, RoundedCornerShape(CheckinRadius.md))
            // Las tareas consumen su propio tap (y el deslizamiento cancela este), así que
            // solo cierra tocando un hueco de la columna.
            .pointerInput(Unit) { detectTapGestures(onTap = { onCollapse() }) }
            .padding(CheckinSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(column.name, style = CheckinType.heading.copy(color = CheckinText), modifier = Modifier.weight(1f))
            Text(tasks.size.toString(), style = CheckinType.caption.copy(color = CheckinTextMuted), modifier = Modifier.padding(end = CheckinSpacing.md))
            PressableScale(onClick = onCollapse, scaleTo = 0.9f) { AppIcon("minimize-2", size = 18.dp, tint = CheckinTextMuted) }
        }
        val hints = listOfNotNull(
            nextColumnName?.takeIf { onAdvance != null }?.let { "Desliza → a $it" },
            "← eliminar".takeIf { onDelete != null },
        )
        if (tasks.isNotEmpty() && hints.isNotEmpty()) {
            Text(hints.joinToString(" · "), style = CheckinType.caption.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.xs))
        }
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(top = CheckinSpacing.md).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
        ) {
            if (tasks.isEmpty()) {
                Text("No hay tareas.", style = CheckinType.body.copy(color = CheckinTextMuted))
            }
            tasks.forEach { todo ->
                key(todo.id) {
                    val project = projectOf?.invoke(todo)
                    TaskSwipeRow(
                        title = todo.title,
                        icon = project?.let { it.icon.ifBlank { "folder" } },
                        tint = projectTint(project?.color),
                        large = true,
                        onOpen = { onTaskClick(todo) },
                        onPromote = onAdvance?.let { advance -> { advance(todo) } },
                        onDelete = onDelete?.let { delete -> { delete(todo) } },
                    )
                }
            }
        }
    }
}

/** Los controles de una lista en modo "ordenar listas". */
internal class ArrangeControls(
    val onMoveLeft: (() -> Unit)?,
    val onMoveRight: (() -> Unit)?,
    val onRename: () -> Unit,
    val onDelete: (() -> Unit)?,
)

/** Cabecera de una lista mientras se ordenan: quitar, nombre (tocar = renombrar) y mover. */
@Composable
private fun ArrangeHeader(name: String, controls: ArrangeControls) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs)) {
        controls.onDelete?.let { delete ->
            PressableScale(onClick = delete, scaleTo = 0.85f) {
                Box(modifier = Modifier.size(20.dp).background(CheckinDanger, CircleShape), contentAlignment = Alignment.Center) {
                    AppIcon("minus", size = 12.dp, tint = Color.White)
                }
            }
        }
        PressableScale(onClick = controls.onRename, scaleTo = 0.95f, modifier = Modifier.weight(1f)) {
            Text(name, style = CheckinType.label.copy(color = CheckinText), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ArrowButton("chevron-left", controls.onMoveLeft)
        ArrowButton("chevron-right", controls.onMoveRight)
    }
}

@Composable
private fun ArrowButton(icon: String, onClick: (() -> Unit)?) {
    val tint = if (onClick != null) CheckinText else CheckinTextMuted.copy(alpha = 0.3f)
    PressableScale(onClick = { onClick?.invoke() }, scaleTo = 0.85f) {
        Box(modifier = Modifier.size(26.dp).background(CheckinSurfaceElevated, CircleShape), contentAlignment = Alignment.Center) {
            AppIcon(icon, size = 14.dp, tint = tint)
        }
    }
}

/** Spec (KanbanMobileBoard.tsx "Nueva lista"): una casilla más del tablero, no un botón aparte. */
@Composable
private fun NewListTile(onClick: () -> Unit) {
    PressableScale(onClick = onClick, scaleTo = 0.97f) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .dashedBorder(CheckinTextMuted.copy(alpha = 0.3f), CheckinRadius.md)
                .padding(vertical = CheckinSpacing.xl),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon("plus", size = 14.dp, tint = CheckinTextMuted.copy(alpha = 0.7f))
            Text("Nueva lista", style = CheckinType.label.copy(color = CheckinTextMuted.copy(alpha = 0.7f)), modifier = Modifier.padding(start = CheckinSpacing.xs))
        }
    }
}
