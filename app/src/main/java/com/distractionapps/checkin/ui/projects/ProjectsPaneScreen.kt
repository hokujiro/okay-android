package com.distractionapps.checkin.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.animateScrollBy
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.domain.projects.BACKLOG_COLUMN
import com.distractionapps.checkin.domain.projects.mergeAllColumns
import com.distractionapps.checkin.domain.projects.parseColumns
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.Chip
import com.distractionapps.checkin.ui.common.MiniFab
import com.distractionapps.checkin.ui.common.SpeedDial
import com.distractionapps.checkin.ui.common.SpeedDialAction
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.topSafeArea
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import com.distractionapps.checkin.ui.theme.projectTint
import kotlinx.coroutines.launch

/**
 * Spec (ProjectsPane.tsx): chips de proyecto ("Todos" + cada proyecto) sobre
 * un tablero por página, con los dos botones flotantes (backlog global +
 * crear). Se pasa de un tablero a otro deslizando o tocando el chip.
 */
@Composable
fun ProjectsPaneScreen(onOpenProject: (String?) -> Unit, onOpenCalendar: () -> Unit, viewModel: ProjectsPaneViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    // Página 0 = "Todos", página i = proyecto i - 1.
    val pagerState = rememberPagerState(pageCount = { state.projects.size + 1 })
    val chipsState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selectedId = state.projects.getOrNull(pagerState.currentPage - 1)?.id
    // Proyecto recién creado: se salta a su página en cuanto aparece en la lista.
    var pendingSelectId by remember { mutableStateOf<String?>(null) }
    var dialExpanded by remember { mutableStateOf(false) }
    var creatingProject by remember { mutableStateOf(false) }
    var pickingProjectForTask by remember { mutableStateOf(false) }
    var addingTaskToProject by remember { mutableStateOf<String?>(null) }
    var addingTaskToColumn by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showGlobalBacklog by remember { mutableStateOf(false) }
    var backlogForceClosed by remember { mutableStateOf(false) }
    var viewingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var managingLabelsFor by remember { mutableStateOf<String?>(null) }
    val backlogDrag = remember { BacklogDragState() }

    val mergedColumns = remember(state.projects) { mergeAllColumns(state.projects.map { it.columns }) }
    val backlogTodos = remember(state.allTodos) { state.allTodos.filter { it.columnId == BACKLOG_COLUMN.id } }
    val projectsById = remember(state.projects) { state.projects.associateBy { it.id } }

    LaunchedEffect(pendingSelectId, state.projects) {
        val id = pendingSelectId ?: return@LaunchedEffect
        val index = state.projects.indexOfFirst { it.id == id }
        if (index >= 0) {
            pendingSelectId = null
            pagerState.animateScrollToPage(index + 1)
        }
    }
    // Los chips siguen a la página asentada, no a currentPage: esa cambia a mitad del deslizamiento
    // (y puede volver atrás), lo que encendía y apagaba los chips. Y la fila solo se mueve si el chip
    // elegido no se ve entero, en vez de saltar a ponerlo el primero cada vez.
    val chipPage = pagerState.settledPage
    LaunchedEffect(chipPage) {
        val info = chipsState.layoutInfo
        val item = info.visibleItemsInfo.find { it.index == chipPage }
        when {
            item == null -> chipsState.animateScrollToItem(chipPage)
            item.offset < info.viewportStartOffset -> chipsState.animateScrollBy((item.offset - info.viewportStartOffset).toFloat())
            item.offset + item.size > info.viewportEndOffset -> chipsState.animateScrollBy((item.offset + item.size - info.viewportEndOffset).toFloat())
        }
    }

    // Reordenar chips: mantener pulsado levanta el chip y se arrastra. Mientras dura, el orden
    // vive aquí (local) y al soltar se guarda; luego la página sigue al proyecto que se veía.
    var chipOrder by remember { mutableStateOf<List<ProjectEntity>?>(null) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current
    val chipGapPx = with(LocalDensity.current) { CheckinSpacing.sm.toPx() }
    var shownProjectId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pagerState.currentPage) { shownProjectId = state.projects.getOrNull(pagerState.currentPage - 1)?.id }
    LaunchedEffect(state.projects) {
        val index = state.projects.indexOfFirst { it.id == shownProjectId }
        if (index >= 0 && index + 1 != pagerState.currentPage) pagerState.scrollToPage(index + 1)
    }

    fun dragChipBy(dx: Float) {
        val order = chipOrder ?: return
        val id = draggingId ?: return
        dragOffset += dx
        val items = chipsState.layoutInfo.visibleItemsInfo
        val me = items.find { it.key == id } ?: return
        val index = order.indexOfFirst { it.id == id }
        val center = me.offset + me.size / 2f + dragOffset
        val next = order.getOrNull(index + 1)?.let { p -> items.find { it.key == p.id } }
        val prev = order.getOrNull(index - 1)?.let { p -> items.find { it.key == p.id } }
        if (next != null && center > next.offset + next.size / 2f) {
            chipOrder = order.toMutableList().apply { add(index + 1, removeAt(index)) }
            dragOffset -= next.size + chipGapPx
        } else if (prev != null && center < prev.offset + prev.size / 2f) {
            chipOrder = order.toMutableList().apply { add(index - 1, removeAt(index)) }
            dragOffset += prev.size + chipGapPx
        }
    }

    fun endChipDrag() {
        chipOrder?.let { order -> if (order.map { it.id } != state.projects.map { it.id }) viewModel.reorder(order.map { it.id }) }
        chipOrder = null
        draggingId = null
        dragOffset = 0f
    }

    fun selectPage(page: Int) {
        scope.launch { pagerState.animateScrollToPage(page) }
    }

    Box(modifier = Modifier.fillMaxSize().topSafeArea()) {
        Column(modifier = Modifier.fillMaxSize().padding(top = CheckinSpacing.lg)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = CheckinSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LazyRow(state = chipsState, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    item { Chip(label = "Todos", selected = chipPage == 0, onClick = { selectPage(0) }) }
                    itemsIndexed(chipOrder ?: state.projects, key = { _, project -> project.id }) { _, project ->
                        val dragging = draggingId == project.id
                        val page = state.projects.indexOfFirst { it.id == project.id } + 1
                        Box(
                            modifier = Modifier
                                .then(if (dragging) Modifier.zIndex(1f) else Modifier.animateItem())
                                .graphicsLayer {
                                    if (dragging) {
                                        translationX = dragOffset
                                        scaleX = 1.08f
                                        scaleY = 1.08f
                                    }
                                }
                                .pointerInput(project.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            chipOrder = state.projects
                                            draggingId = project.id
                                            dragOffset = 0f
                                        },
                                        onDrag = { change, amount -> change.consume(); dragChipBy(amount.x) },
                                        onDragEnd = ::endChipDrag,
                                        onDragCancel = ::endChipDrag,
                                    )
                                },
                        ) {
                            Chip(label = project.name, icon = project.icon.ifBlank { null }, tint = projectTint(project.color), selected = chipPage == page, onClick = { selectPage(page) })
                        }
                    }
                }
            }

            if (state.projects.isEmpty()) {
                Text(
                    "Crea un proyecto para empezar.",
                    style = CheckinType.body.copy(color = CheckinTextMuted),
                    modifier = Modifier.padding(horizontal = CheckinSpacing.lg).padding(top = CheckinSpacing.xl),
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    key = { page -> if (page == 0) "all" else state.projects.getOrNull(page - 1)?.id ?: "page-$page" },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) { page ->
                    val project = state.projects.getOrNull(page - 1)
                    val nextColumnOf = { todo: TodoEntity ->
                        val columns = projectsById[todo.projectId]?.let { parseColumns(it.columns) } ?: emptyList()
                        columns.indexOfFirst { it.id == todo.columnId }.takeIf { it >= 0 }?.let { columns.getOrNull(it + 1) }
                    }
                    val boardModifier = Modifier.fillMaxSize().padding(horizontal = CheckinSpacing.lg).padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.lg)
                    // Solo el tablero de la página visible recibe arrastres desde el backlog.
                    val pageBacklogDrag = backlogDrag.takeIf { page == pagerState.currentPage }
                    if (page == 0) {
                        ProjectKanbanBoard(
                            columns = mergedColumns,
                            tasksByColumn = { columnId ->
                                state.allTodos.filter { it.columnId == columnId && it.columnId != BACKLOG_COLUMN.id }
                            },
                            onTaskClick = { viewingTodo = it },
                            onAddTask = null,
                            onMoveTask = { todoId, columnId ->
                                state.allTodos.find { it.id == todoId }?.let { viewModel.moveTaskValidated(it, columnId) }
                            },
                            onSendToBacklog = { viewModel.sendToBacklog(it) },
                            onDeleteTask = { viewModel.removeTodo(it) },
                            onScheduleTask = { todo, date -> viewModel.setDueDate(todo, date) },
                            backlogDrag = pageBacklogDrag,
                            nextColumnOf = nextColumnOf,
                            projectOf = { projectsById[it.projectId] },
                            modifier = boardModifier,
                        )
                    } else if (project != null) {
                        val columns = remember(project.columns) { parseColumns(project.columns) }
                        // Dentro de un proyecto las tarjetas llevan su icono, pero no su color: con todas
                        // del mismo tono no distinguiría nada y taparía el color propio de cada tarjeta.
                        val iconOnly = remember(project) { project.copy(color = null) }
                        ProjectKanbanBoard(
                            columns = columns,
                            tasksByColumn = { columnId -> state.allTodos.filter { it.projectId == project.id && it.columnId == columnId } },
                            onTaskClick = { viewingTodo = it },
                            onAddTask = { columnId -> addingTaskToColumn = project.id to columnId },
                            onMoveTask = { todoId, columnId ->
                                state.allTodos.find { it.id == todoId }?.let { viewModel.moveTaskValidated(it, columnId) }
                            },
                            onSendToBacklog = { viewModel.sendToBacklog(it) },
                            onDeleteTask = { viewModel.removeTodo(it) },
                            onScheduleTask = { todo, date -> viewModel.setDueDate(todo, date) },
                            backlogDrag = pageBacklogDrag,
                            nextColumnOf = nextColumnOf,
                            columnActions = remember(project.id) { viewModel.columnActions(project.id) },
                            projectOf = { iconOnly },
                            modifier = boardModifier,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(CheckinSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
        ) {
            MiniFab(icon = "inbox", label = "Backlog", badge = backlogTodos.size, onClick = { showGlobalBacklog = true; backlogForceClosed = false })
            MiniFab(icon = "calendar", label = "Calendario", onClick = onOpenCalendar)
            SpeedDial(
                expanded = dialExpanded,
                onToggle = { dialExpanded = !dialExpanded },
                actions = buildList {
                    if (state.projects.isNotEmpty()) {
                        add(
                            SpeedDialAction("check-square", "Nueva tarea") {
                                when {
                                    selectedId != null -> addingTaskToProject = selectedId
                                    state.projects.size == 1 -> addingTaskToProject = state.projects.first().id
                                    else -> pickingProjectForTask = true
                                }
                            },
                        )
                    }
                    add(SpeedDialAction("folder", "Nuevo proyecto") { creatingProject = true })
                },
            )
        }
    }

    // Tocar una tarea abre su ficha; "Editar" pasa al editor. Se lee la fila viva
    // del estado para que etiquetas y columna se vean al cambiarlas.
    viewingTodo?.let { snapshot ->
        val todo = state.allTodos.find { it.id == snapshot.id } ?: snapshot
        TodoDetailDialog(
            todo = todo,
            project = projectsById[todo.projectId],
            onDismiss = { viewingTodo = null },
            onNoteChange = { viewModel.setNote(todo, it) },
            onEdit = { viewingTodo = null; editingTodo = todo },
        )
    }

    editingTodo?.let { snapshot ->
        val todo = state.allTodos.find { it.id == snapshot.id } ?: snapshot
        val project = projectsById[todo.projectId]
        val columns = remember(project?.columns) { project?.let { parseColumns(it.columns) } ?: mergedColumns }
        val labels = remember(state.allLabels, todo.projectId) { state.allLabels.filter { it.projectId == todo.projectId } }
        TodoEditDialog(
            todo = todo,
            columns = columns,
            labels = labels,
            onDismiss = { editingTodo = null },
            onTitleChange = { viewModel.updateTitle(todo, it) },
            onDueDateChange = { viewModel.setDueDate(todo, it) },
            onToggleLabel = { viewModel.toggleLabel(todo, it) },
            onMove = { viewModel.moveTaskValidated(todo, it) },
            onDelete = { viewModel.removeTodo(todo); editingTodo = null },
            onManageLabels = todo.projectId?.let { id -> { managingLabelsFor = id } },
        )
    }

    managingLabelsFor?.let { projectId ->
        LabelsDialog(
            labels = state.allLabels.filter { it.projectId == projectId && !it.deleted },
            onDismiss = { managingLabelsFor = null },
            onCreate = { name, color -> viewModel.createLabelAndGetIdAsync(projectId, name, color) },
            onUpdate = { label, name, color -> viewModel.updateLabel(label, name, color) },
            onDelete = { viewModel.removeLabel(it) },
        )
    }

    if (creatingProject) {
        ProjectCreateDialog(
            title = "Nuevo proyecto",
            onDismiss = { creatingProject = false },
            onConfirm = { name, icon, color ->
                viewModel.createProject(name, icon, color) { id -> pendingSelectId = id }
                creatingProject = false
            },
        )
    }

    if (pickingProjectForTask) {
        ProjectPickerDialog(
            projects = state.projects,
            onDismiss = { pickingProjectForTask = false },
            onPick = { project ->
                pickingProjectForTask = false
                addingTaskToProject = project.id
            },
        )
    }

    addingTaskToProject?.let { projectId ->
        TodoCreateDialog(
            title = "Nueva en backlog",
            labels = state.allLabels.filter { it.projectId == projectId },
            onDismiss = { addingTaskToProject = null },
            onCreateLabel = { name, color -> viewModel.createLabelAndGetId(projectId, name, color) },
            onConfirm = { title, labelIds, _ ->
                viewModel.addTaskToBacklogWithLabels(projectId, title, labelIds)
                addingTaskToProject = null
            },
        )
    }

    addingTaskToColumn?.let { (projectId, columnId) ->
        TodoCreateDialog(
            title = "Nueva tarea",
            labels = state.allLabels.filter { it.projectId == projectId },
            onDismiss = { addingTaskToColumn = null },
            onCreateLabel = { name, color -> viewModel.createLabelAndGetId(projectId, name, color) },
            onConfirm = { title, labelIds, _ ->
                viewModel.addTaskToColumnWithLabels(projectId, columnId, title, labelIds)
                addingTaskToColumn = null
            },
        )
    }

    GlobalBacklogDrawer(
        visible = showGlobalBacklog,
        forceUnmounted = backlogForceClosed,
        items = backlogTodos,
        projectsById = projectsById,
        onClose = { showGlobalBacklog = false },
        drag = backlogDrag,
        onDragEnd = {
            val drop = backlogDrag.end()
            if (drop != null) {
                viewModel.moveTaskValidated(drop.first, drop.second)
                showGlobalBacklog = false
                backlogForceClosed = true
            }
        },
        onAddTask = {
            showGlobalBacklog = false
            when {
                selectedId != null -> addingTaskToProject = selectedId
                state.projects.size == 1 -> addingTaskToProject = state.projects.first().id
                state.projects.size > 1 -> pickingProjectForTask = true
            }
        },
        onOpenItem = { todo -> showGlobalBacklog = false; onOpenProject(todo.projectId) },
        onPromote = { viewModel.promote(it) },
        onDelete = { viewModel.removeTodo(it) },
    )
}

