package com.distractionapps.checkin.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.data.db.entity.ProjectNoteEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.domain.projects.BACKLOG_COLUMN
import com.distractionapps.checkin.domain.projects.ProjectColumn
import com.distractionapps.checkin.domain.projects.parseLabelIds
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.Chip
import com.distractionapps.checkin.ui.common.IconTabOption
import com.distractionapps.checkin.ui.common.IconTabs
import com.distractionapps.checkin.ui.common.NamePromptDialog
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import com.distractionapps.checkin.ui.theme.QuickLabelColors

private enum class BoardMode { BOARD, BACKLOG, LOG }

/**
 * Spec (ProjectBoardView.tsx / proyectos/[id].tsx): 3 pestañas (Tablero,
 * Backlog, Completadas) + filtro de labels colapsable + menú "⋮" del
 * proyecto. El tablero usa pared masonry + arrastre real (ver KanbanBoard.kt
 * para las desviaciones documentadas de esa parte). DESVIACIÓN DOCUMENTADA:
 * no implementa la regla de "archivar" tareas completadas hace más de una
 * semana fuera del tablero (aquí "Done" siempre muestra todo). La fecha
 * límite es un campo de texto `YYYY-MM-DD` en vez de un selector visual.
 */
@Composable
fun ProjectBoardScreen(projectId: String?, onBack: () -> Unit, viewModel: ProjectBoardViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var mode by remember { mutableStateOf(BoardMode.BOARD) }
    var viewingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var addingTaskToColumn by remember { mutableStateOf<String?>(null) }
    var addingToBacklog by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var showLabels by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    var filterBarOpen by remember { mutableStateOf(false) }

    LaunchedEffect(projectId) { viewModel.select(projectId) }

    val backlogTodos = remember(state.todos) { state.todos.filter { it.columnId == BACKLOG_COLUMN.id } }
    val completedTodos = remember(state.todos) {
        state.todos.filter { it.completedAt != null }.sortedByDescending { it.completedAt }
    }
    val filteredBacklog = remember(backlogTodos, state.filterLabelIds) {
        backlogTodos.filter { state.filterLabelIds.isEmpty() || parseLabelIds(it.labelIds).any { id -> id in state.filterLabelIds } }
    }
    val filteredCompleted = remember(completedTodos, state.filterLabelIds) {
        completedTodos.filter { state.filterLabelIds.isEmpty() || parseLabelIds(it.labelIds).any { id -> id in state.filterLabelIds } }
    }

    Screen(scroll = false) {
        ScreenHeader(title = state.project?.name ?: "Todos", onBack = onBack, bottomSpacing = 0.dp) {
            if (mode == BoardMode.BOARD && state.project != null) {
                PressableScale(onClick = { mode = BoardMode.BACKLOG }, scaleTo = 0.95f) {
                    Row(
                        modifier = Modifier.background(CheckinSurface, RoundedCornerShape(CheckinRadius.pill)).padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        AppIcon("inbox", size = 14.dp, tint = CheckinTextMuted)
                        Text(backlogTodos.size.toString(), style = CheckinType.caption.copy(color = CheckinTextMuted))
                    }
                }
            }
            if (state.project != null) {
                PressableScale(onClick = { showMenu = true }, scaleTo = 0.9f) { AppIcon("more-vertical", tint = CheckinTextMuted) }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md)) {
            IconTabs(
                options = listOf(
                    IconTabOption("board", "columns", "Tablero"),
                    IconTabOption("backlog", "inbox", "Backlog"),
                    IconTabOption("log", "clock", "Completadas"),
                ),
                selectedKey = mode.name.lowercase(),
                onSelect = { key -> mode = BoardMode.valueOf(key.uppercase()) },
            )
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            if (state.labels.isNotEmpty()) {
                PressableScale(onClick = { filterBarOpen = !filterBarOpen }, scaleTo = 0.9f) {
                    Row(
                        modifier = Modifier
                            .background(if (state.filterLabelIds.isNotEmpty()) CheckinAccent else CheckinSurface, RoundedCornerShape(CheckinRadius.pill))
                            .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        AppIcon("tag", size = 14.dp, tint = if (state.filterLabelIds.isNotEmpty()) com.distractionapps.checkin.ui.theme.CheckinOnAccent else CheckinTextMuted)
                        if (state.filterLabelIds.isNotEmpty()) {
                            Text(state.filterLabelIds.size.toString(), style = CheckinType.caption.copy(color = com.distractionapps.checkin.ui.theme.CheckinOnAccent))
                        }
                    }
                }
            }
        }

        if (filterBarOpen && state.labels.isNotEmpty()) {
            LazyRow(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                items(state.labels, key = { it.id }) { label ->
                    Chip(label = label.name, selected = label.id in state.filterLabelIds, onClick = { viewModel.toggleFilterLabel(label.id) })
                }
                item {
                    PressableScale(onClick = { showLabels = true }, scaleTo = 0.9f) {
                        Box(modifier = Modifier.border(1.dp, com.distractionapps.checkin.ui.theme.CheckinBorder, CircleShape).padding(CheckinSpacing.xs)) {
                            AppIcon("tag", size = 14.dp, tint = CheckinTextMuted)
                        }
                    }
                }
            }
        }

        when (mode) {
            BoardMode.BOARD -> ProjectKanbanBoard(
                columns = state.columns,
                tasksByColumn = { columnId ->
                    state.todos.filter { todo ->
                        todo.columnId == columnId && (state.filterLabelIds.isEmpty() || parseLabelIds(todo.labelIds).any { it in state.filterLabelIds })
                    }
                },
                onTaskClick = { viewingTodo = it },
                onAddTask = { addingTaskToColumn = it },
                onMoveTask = { todoId, columnId -> viewModel.moveTodo(todoId, columnId) },
                onSendToBacklog = { viewModel.sendToBacklog(it) },
                onDeleteTask = { viewModel.removeTodo(it) },
                onScheduleTask = { todo, date -> viewModel.setDueDate(todo, date) },
                columnActions = state.project?.let { project -> remember(project.id) { viewModel.columnActions(project.id) } },
                // Icono del proyecto en cada tarjeta, sin su color (ver ProjectsPaneScreen).
                projectOf = state.project?.let { project -> project.copy(color = null).let { iconOnly -> { iconOnly } } },
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = CheckinSpacing.lg),
            )
            BoardMode.BACKLOG -> BacklogListView(
                todos = filteredBacklog,
                labels = state.labels,
                hideEmptyGroups = state.filterLabelIds.isNotEmpty(),
                onAddTodo = { addingToBacklog = true },
                onOpenTodo = { viewingTodo = it },
                onPromote = { viewModel.promote(it) },
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = CheckinSpacing.lg),
            )
            BoardMode.LOG -> CompletedLogView(
                todos = filteredCompleted,
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = CheckinSpacing.lg),
            )
        }
    }

    // Tocar una tarea abre su ficha; "Editar" pasa al editor. Se lee la fila viva
    // del estado para que etiquetas y columna se vean al cambiarlas.
    viewingTodo?.let { snapshot ->
        val todo = state.todos.find { it.id == snapshot.id } ?: snapshot
        TodoDetailDialog(
            todo = todo,
            project = state.project,
            onDismiss = { viewingTodo = null },
            onNoteChange = { viewModel.setNote(todo, it) },
            onEdit = { viewingTodo = null; editingTodo = todo },
        )
    }

    editingTodo?.let { snapshot ->
        val todo = state.todos.find { it.id == snapshot.id } ?: snapshot
        TodoEditDialog(
            todo = todo,
            columns = state.columns,
            labels = state.labels,
            onDismiss = { editingTodo = null },
            onTitleChange = { viewModel.updateTitle(todo, it) },
            onDueDateChange = { viewModel.setDueDate(todo, it) },
            onToggleLabel = { viewModel.toggleLabel(todo, it) },
            onMove = { viewModel.moveTodo(todo.id, it) },
            onDelete = { viewModel.removeTodo(todo); editingTodo = null },
            onManageLabels = { showLabels = true },
        )
    }

    addingTaskToColumn?.let { columnId ->
        TodoCreateDialog(
            title = "Nueva tarea",
            labels = state.labels,
            onDismiss = { addingTaskToColumn = null },
            onCreateLabel = { name, color -> viewModel.createLabelAndGetId(name, color) },
            onConfirm = { title, labelIds, _ ->
                viewModel.addTaskWithLabels(columnId, title, labelIds)
                addingTaskToColumn = null
            },
        )
    }

    if (addingToBacklog) {
        TodoCreateDialog(
            title = "Nueva en backlog",
            labels = state.labels,
            onDismiss = { addingToBacklog = false },
            onCreateLabel = { name, color -> viewModel.createLabelAndGetId(name, color) },
            onConfirm = { title, labelIds, _ ->
                viewModel.addTaskToBacklogWithLabels(title, labelIds)
                addingToBacklog = false
            },
        )
    }

    if (showNotes) {
        ProjectNotesDialog(
            notes = state.notes,
            onDismiss = { showNotes = false },
            onAdd = { viewModel.addNote() },
            onSave = { note, title, body -> viewModel.updateNote(note, title, body) },
            onRemove = { viewModel.removeNote(it) },
        )
    }

    if (showLabels) {
        LabelsDialog(
            labels = state.labels,
            onDismiss = { showLabels = false },
            onCreate = { name, color -> viewModel.createLabel(name, color) },
            onUpdate = { label, name, color -> viewModel.updateLabel(label, name, color) },
            onDelete = { viewModel.removeLabel(it) },
        )
    }

    if (showMenu) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showMenu = false },
            title = { Text("Proyecto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    PressableScale(onClick = { showMenu = false; showNotes = true }, scaleTo = 0.98f) { Text("Notas", style = CheckinType.body.copy(color = CheckinText)) }
                    PressableScale(onClick = { showMenu = false; renaming = true }, scaleTo = 0.98f) { Text("Editar proyecto", style = CheckinType.body.copy(color = CheckinText)) }
                    PressableScale(onClick = { showMenu = false; confirmingDelete = true }, scaleTo = 0.98f) {
                        Text("Eliminar proyecto", style = CheckinType.body.copy(color = com.distractionapps.checkin.ui.theme.CheckinDanger))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMenu = false }) { Text("Cerrar") } },
        )
    }

    if (renaming) {
        NamePromptDialog(
            title = "Renombrar proyecto",
            initialName = state.project?.name ?: "",
            onDismiss = { renaming = false },
            onConfirm = { name, _, _ ->
                state.project?.let { viewModel.renameProject(it, name, it.icon) }
                renaming = false
            },
        )
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("¿Eliminar este proyecto?") },
            text = { Text("Las tareas sin terminar se eliminarán. Las completadas se conservan en el historial.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    state.project?.let { viewModel.removeProject(it.id, onBack) }
                }) { Text("Eliminar", color = com.distractionapps.checkin.ui.theme.CheckinDanger) }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Cancelar") } },
        )
    }
}

private const val NO_LABEL_GROUP = "__none__"

/** Spec (BacklogList.tsx): tareas del backlog agrupadas por su primera etiqueta. */
@Composable
private fun BacklogListView(
    todos: List<TodoEntity>,
    labels: List<ProjectLabelEntity>,
    hideEmptyGroups: Boolean,
    onAddTodo: (labelId: String?) -> Unit,
    onOpenTodo: (TodoEntity) -> Unit,
    onPromote: (TodoEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    data class Group(val key: String, val label: ProjectLabelEntity?, val items: List<TodoEntity>)

    val groups = remember(todos, labels) {
        (labels.map { Group(it.id, it, emptyList()) } + Group(NO_LABEL_GROUP, null, emptyList()))
            .map { group ->
                group.copy(
                    items = todos.filter { todo ->
                        val ids = parseLabelIds(todo.labelIds)
                        if (group.key == NO_LABEL_GROUP) ids.isEmpty() else ids.firstOrNull() == group.key
                    }.sortedBy { it.sortOrder },
                )
            }
            .filter { if (hideEmptyGroups) it.items.isNotEmpty() else it.key != NO_LABEL_GROUP || it.items.isNotEmpty() }
    }

    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        groups.forEach { group ->
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.sm), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    if (group.label != null) {
                        val color = runCatching { Color(android.graphics.Color.parseColor(group.label.color)) }.getOrDefault(CheckinSurface)
                        Box(modifier = Modifier.background(color, RoundedCornerShape(CheckinRadius.pill)).padding(horizontal = CheckinSpacing.sm, vertical = 2.dp)) {
                            Text(group.label.name, style = CheckinType.caption.copy(color = Color(0xFF0A0A0A), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                        }
                    } else {
                        Text("Sin etiqueta", style = CheckinType.label.copy(color = CheckinTextMuted))
                    }
                    Text(group.items.size.toString(), style = CheckinType.caption.copy(color = CheckinTextMuted))
                }
                PressableScale(onClick = { onAddTodo(group.label?.id) }, scaleTo = 0.9f) { AppIcon("plus", size = 16.dp, tint = CheckinTextMuted) }
            }
            group.items.forEach { todo ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .background(
                            todo.color?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: CheckinSurface,
                            RoundedCornerShape(CheckinRadius.sm),
                        )
                        .clickable { onOpenTodo(todo) }
                        .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                ) {
                    Text(todo.title, style = CheckinType.caption.copy(color = CheckinText), modifier = Modifier.weight(1f))
                    PressableScale(onClick = { onPromote(todo) }, scaleTo = 0.9f) { AppIcon("arrow-right-circle", size = 16.dp, tint = CheckinTextMuted) }
                }
            }
            Spacer(Modifier.height(if (group.items.isNotEmpty()) CheckinSpacing.lg else CheckinSpacing.sm))
        }

        PressableScale(onClick = { onAddTodo(null) }, scaleTo = 0.97f) {
            Row(
                modifier = Modifier.border(1.dp, CheckinBorder, RoundedCornerShape(CheckinRadius.pill)).padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            ) {
                AppIcon("plus", size = 14.dp, tint = CheckinTextMuted)
                Text("Nueva tarea", style = CheckinType.caption.copy(color = CheckinText))
            }
        }
    }
}

/** Spec (CompletedLog.tsx): tareas completadas agrupadas por día (Hoy/Ayer/fecha). */
@Composable
private fun CompletedLogView(todos: List<TodoEntity>, modifier: Modifier = Modifier) {
    if (todos.isEmpty()) {
        Text("Aún no has completado ninguna tarea en este proyecto.", style = CheckinType.body.copy(color = CheckinTextMuted), modifier = modifier.padding(top = CheckinSpacing.lg))
        return
    }

    data class Day(val date: String, val items: MutableList<TodoEntity>)

    val today = remember { dateKey() }
    val days = remember(todos) {
        val result = mutableListOf<Day>()
        for (todo in todos) {
            val date = todo.completedAt?.take(10) ?: continue
            val last = result.lastOrNull()
            if (last != null && last.date == date) last.items.add(todo) else result.add(Day(date, mutableListOf(todo)))
        }
        result
    }

    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        days.forEach { day ->
            val label = if (day.date == today) "Hoy" else day.date
            Row(modifier = Modifier.padding(bottom = CheckinSpacing.sm), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = CheckinType.label.copy(color = CheckinTextMuted))
                Text(day.items.size.toString(), style = CheckinType.caption.copy(color = CheckinTextMuted))
            }
            day.items.forEach { todo ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .background(CheckinSurface, RoundedCornerShape(CheckinRadius.sm))
                        .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                ) {
                    AppIcon("check", size = 13.dp, tint = CheckinAccent)
                    Text(todo.title, style = CheckinType.caption.copy(color = CheckinText), modifier = Modifier.weight(1f), maxLines = 2)
                    Text(todo.completedAt?.drop(11)?.take(5) ?: "", style = CheckinType.caption.copy(color = CheckinTextMuted))
                }
            }
            Spacer(Modifier.height(CheckinSpacing.lg))
        }
    }
}

@Composable
private fun ProjectNotesDialog(
    notes: List<ProjectNoteEntity>,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onSave: (ProjectNoteEntity, String, String) -> Unit,
    onRemove: (ProjectNoteEntity) -> Unit,
) {
    var editing by remember { mutableStateOf<ProjectNoteEntity?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Notas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                notes.forEach { note ->
                    PressableScale(onClick = { editing = note }, scaleTo = 0.98f) {
                        Column(modifier = Modifier.fillMaxWidth().background(CheckinSurface, RoundedCornerShape(CheckinRadius.sm)).padding(CheckinSpacing.sm)) {
                            Text(note.title.ifBlank { "(sin título)" }, style = CheckinType.body.copy(color = CheckinText))
                            if (note.body.isNotBlank()) Text(note.body, style = CheckinType.caption.copy(color = CheckinTextMuted), maxLines = 2)
                        }
                    }
                }
                AppButton(label = "+ Nueva nota", onClick = onAdd, variant = ButtonVariant.SECONDARY, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )

    editing?.let { note ->
        var title by remember(note.id) { mutableStateOf(note.title) }
        var body by remember(note.id) { mutableStateOf(note.body) }
        AlertDialog(
            onDismissRequest = { onSave(note, title, body); editing = null },
            title = { Text("Nota") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    CheckinTextField(value = title, onValueChange = { title = it }, placeholder = "Título", modifier = Modifier.fillMaxWidth())
                    CheckinTextField(value = body, onValueChange = { body = it }, placeholder = "Contenido", modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = { onSave(note, title, body); editing = null }) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { onRemove(note); editing = null }) { Text("Eliminar", color = com.distractionapps.checkin.ui.theme.CheckinDanger) } },
        )
    }
}

@Composable
private fun LabelCreateDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(QuickLabelColors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo label") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                CheckinTextField(value = name, onValueChange = { name = it }, placeholder = "Nombre", modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    QuickLabelColors.forEach { swatch ->
                        PressableScale(onClick = { color = swatch }, scaleTo = 0.9f) {
                            Box(
                                modifier = Modifier
                                    .height(28.dp).width(28.dp)
                                    .background(swatch, CircleShape)
                                    .then(if (swatch == color) Modifier.border(2.dp, CheckinText, CircleShape) else Modifier),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) onCreate(name, String.format("#%06X", 0xFFFFFF and color.toArgb()))
                onDismiss()
            }) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
