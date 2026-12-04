package com.distractionapps.checkin.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.data.db.entity.ProjectNoteEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.data.repository.ProjectRepository
import com.distractionapps.checkin.domain.projects.BACKLOG_COLUMN
import com.distractionapps.checkin.domain.projects.DEFAULT_COLUMNS
import com.distractionapps.checkin.domain.projects.ProjectColumn
import com.distractionapps.checkin.domain.projects.doneColumnId
import com.distractionapps.checkin.domain.projects.mergeAllColumns
import com.distractionapps.checkin.domain.projects.parseColumns
import com.distractionapps.checkin.domain.projects.parseLabelIds
import com.distractionapps.checkin.domain.projects.todoColumnId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProjectBoardUiState(
    val loaded: Boolean = false,
    val project: ProjectEntity? = null,
    val columns: List<ProjectColumn> = DEFAULT_COLUMNS,
    val labels: List<ProjectLabelEntity> = emptyList(),
    val todos: List<TodoEntity> = emptyList(),
    val notes: List<ProjectNoteEntity> = emptyList(),
    val filterLabelIds: Set<String> = emptySet(),
)

/** Spec (ProjectBoardView.tsx / proyectos/[id].tsx): columnas + tarjetas de un proyecto, o el tablero "Todos" (projectId null). */
@HiltViewModel
class ProjectBoardViewModel @Inject constructor(private val repository: ProjectRepository) : ViewModel() {
    private val projectId = MutableStateFlow<String?>(null)
    private val initialized = MutableStateFlow(false)
    private val filterLabelIds = MutableStateFlow<Set<String>>(emptySet())
    private val mergedColumns = MutableStateFlow(DEFAULT_COLUMNS)

    private val projectFlow = projectId.flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeProject(id) }
    private val labelsFlow = projectId.flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeLabels(id) }
    private val todosFlow = projectId.flatMapLatest { id -> repository.observeTodos(id) }
    private val notesFlow = projectId.flatMapLatest { id -> repository.observeNotes(id) }

    private data class LoadedData(
        val project: ProjectEntity?,
        val labels: List<ProjectLabelEntity>,
        val todos: List<TodoEntity>,
        val notes: List<ProjectNoteEntity>,
    )

    private val dataFlow = combine(projectFlow, labelsFlow, todosFlow, notesFlow, ::LoadedData)

    val uiState: StateFlow<ProjectBoardUiState> = combine(
        dataFlow, filterLabelIds, initialized, mergedColumns,
    ) { data, filters, isInit, merged ->
        val columns = if (data.project != null) parseColumns(data.project.columns) else merged
        ProjectBoardUiState(
            loaded = isInit, project = data.project, columns = columns, labels = data.labels,
            todos = data.todos, notes = data.notes, filterLabelIds = filters,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProjectBoardUiState())

    fun select(id: String?) {
        if (projectId.value == id && initialized.value) return
        projectId.value = id
        filterLabelIds.value = emptySet()
        viewModelScope.launch {
            if (id == null) {
                val all = repository.getAllActiveProjects()
                mergedColumns.value = mergeAllColumns(all.map { it.columns })
            }
            initialized.value = true
        }
    }

    fun addTask(columnId: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val sortOrder = uiState.value.todos.count { it.columnId == columnId }
            repository.createTodo(projectId.value, columnId, title, sortOrder)
        }
    }

    fun addTaskToBacklog(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val state = uiState.first()
            val sortOrder = state.todos.count { it.columnId == BACKLOG_COLUMN.id }
            repository.createTodo(projectId.value, BACKLOG_COLUMN.id, title, sortOrder)
        }
    }

    /** Backlog → primera columna del tablero, el equivalente en un tap de arrastrar la tarjeta fuera. */
    fun promote(todo: TodoEntity) {
        viewModelScope.launch {
            val target = todoColumnId(uiState.value.columns) ?: return@launch
            val sortOrder = uiState.value.todos.count { it.columnId == target }
            repository.moveTodo(todo.id, target, sortOrder)
        }
    }

    fun moveTodo(id: String, columnId: String) {
        viewModelScope.launch {
            val sortOrder = uiState.value.todos.count { it.columnId == columnId }
            repository.moveTodo(id, columnId, sortOrder)
        }
    }

    /** Tablero → backlog, por delante de lo que ya esperaba (como un drop en una lista). */
    fun sendToBacklog(todo: TodoEntity) {
        viewModelScope.launch {
            val waiting = uiState.value.todos.filter { it.columnId == BACKLOG_COLUMN.id }
            val sortOrder = if (waiting.isNotEmpty()) waiting.minOf { it.sortOrder } - 1000 else 0
            repository.moveTodo(todo.id, BACKLOG_COLUMN.id, sortOrder)
        }
    }

    fun updateTitle(todo: TodoEntity, title: String) {
        viewModelScope.launch { repository.updateTodoTitle(todo, title) }
    }

    fun setDueDate(todo: TodoEntity, dueDate: String?) {
        viewModelScope.launch { repository.setTodoDueDate(todo, dueDate) }
    }

    fun setNote(todo: TodoEntity, note: String?) {
        viewModelScope.launch { repository.setTodoNote(todo, note) }
    }

    fun toggleLabel(todo: TodoEntity, labelId: String) {
        viewModelScope.launch {
            val current = parseLabelIds(todo.labelIds).toMutableList()
            if (!current.remove(labelId)) current.add(labelId)
            repository.setTodoLabels(todo, current)
        }
    }

    fun removeTodo(todo: TodoEntity) {
        viewModelScope.launch { repository.removeTodo(todo) }
    }

    fun toggleFilterLabel(id: String) {
        filterLabelIds.value = filterLabelIds.value.toMutableSet().apply { if (!remove(id)) add(id) }
    }

    fun createLabel(name: String, color: String) {
        viewModelScope.launch {
            val id = projectId.value ?: return@launch
            val sortOrder = uiState.value.labels.size
            repository.createLabel(id, name, color, sortOrder)
        }
    }

    suspend fun createLabelAndGetId(name: String, color: String): String {
        val id = projectId.value ?: return ""
        val sortOrder = uiState.value.labels.size
        return repository.createLabel(id, name, color, sortOrder)
    }

    fun addTaskWithLabels(columnId: String, title: String, labelIds: List<String>) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val sortOrder = uiState.value.todos.count { it.columnId == columnId }
            repository.createTodo(projectId.value, columnId, title, sortOrder, labelIds = labelIds)
        }
    }

    fun addTaskToBacklogWithLabels(title: String, labelIds: List<String>) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val sortOrder = uiState.value.todos.count { it.columnId == BACKLOG_COLUMN.id }
            repository.createTodo(projectId.value, BACKLOG_COLUMN.id, title, sortOrder, labelIds = labelIds)
        }
    }

    fun addNote(folder: String? = null) {
        viewModelScope.launch {
            val sortOrder = uiState.value.notes.size
            repository.createNote(projectId.value, folder, sortOrder)
        }
    }

    fun updateNote(note: ProjectNoteEntity, title: String, body: String) {
        viewModelScope.launch { repository.updateNote(note, title, body) }
    }

    fun removeNote(note: ProjectNoteEntity) {
        viewModelScope.launch { repository.removeNote(note) }
    }

    fun renameProject(project: ProjectEntity, name: String, icon: String) {
        viewModelScope.launch { repository.renameProject(project, name, icon, project.color) }
    }

    fun removeProject(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.removeProject(id)
            onDone()
        }
    }

    fun updateLabel(label: ProjectLabelEntity, name: String, color: String) {
        viewModelScope.launch { repository.updateLabel(label, name, color) }
    }

    fun removeLabel(label: ProjectLabelEntity) {
        viewModelScope.launch { repository.removeLabel(label) }
    }

    fun addColumn(projectId: String, name: String) {
        viewModelScope.launch { repository.addColumn(projectId, name) }
    }

    fun renameColumn(projectId: String, columnId: String, name: String) {
        viewModelScope.launch { repository.renameColumn(projectId, columnId, name) }
    }

    fun moveColumn(projectId: String, columnId: String, delta: Int) {
        viewModelScope.launch { repository.moveColumn(projectId, columnId, delta) }
    }

    fun deleteColumn(projectId: String, columnId: String) {
        viewModelScope.launch { repository.deleteColumn(projectId, columnId) }
    }

    /** Las acciones de lista de un proyecto, listas para el tablero. */
    fun columnActions(projectId: String) = ColumnActions(
        onAdd = { addColumn(projectId, it) },
        onRename = { id, name -> renameColumn(projectId, id, name) },
        onMove = { id, delta -> moveColumn(projectId, id, delta) },
        onDelete = { deleteColumn(projectId, it) },
    )

    fun doneColumn(columns: List<ProjectColumn>): String? = doneColumnId(columns)
}
