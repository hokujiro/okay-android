package com.distractionapps.checkin.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.data.repository.ProjectRepository
import com.distractionapps.checkin.domain.projects.BACKLOG_COLUMN
import com.distractionapps.checkin.domain.projects.DEFAULT_COLUMNS
import com.distractionapps.checkin.domain.projects.parseColumns
import com.distractionapps.checkin.domain.projects.parseLabelIds
import com.distractionapps.checkin.domain.projects.todoColumnId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProjectsPaneUiState(
    val projects: List<ProjectEntity> = emptyList(),
    val allTodos: List<TodoEntity> = emptyList(),
    val allLabels: List<ProjectLabelEntity> = emptyList(),
)

@HiltViewModel
class ProjectsPaneViewModel @Inject constructor(private val repository: ProjectRepository) : ViewModel() {
    val uiState: StateFlow<ProjectsPaneUiState> = combine(
        repository.observeProjects(), repository.observeAllTodos(), repository.observeAllLabels(),
    ) { projects, todos, labels ->
        ProjectsPaneUiState(projects, todos, labels)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProjectsPaneUiState())

    fun createProject(name: String, icon: String, color: String?, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.createProject(name, icon, color)
            onDone(id)
        }
    }

    fun reorder(orderedIds: List<String>) {
        viewModelScope.launch { repository.reorderProjects(orderedIds) }
    }

    fun addTaskToBacklog(projectId: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val sortOrder = uiState.value.allTodos.count { it.projectId == projectId && it.columnId == BACKLOG_COLUMN.id }
            repository.createTodo(projectId, BACKLOG_COLUMN.id, title, sortOrder)
        }
    }

    fun addTaskToColumn(projectId: String, columnId: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val sortOrder = uiState.value.allTodos.count { it.projectId == projectId && it.columnId == columnId }
            repository.createTodo(projectId, columnId, title, sortOrder)
        }
    }

    fun addTaskToBacklogWithLabels(projectId: String, title: String, labelIds: List<String>) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val sortOrder = uiState.value.allTodos.count { it.projectId == projectId && it.columnId == BACKLOG_COLUMN.id }
            repository.createTodo(projectId, BACKLOG_COLUMN.id, title, sortOrder, labelIds = labelIds)
        }
    }

    fun addTaskToColumnWithLabels(projectId: String, columnId: String, title: String, labelIds: List<String>, dueDate: String? = null) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val sortOrder = uiState.value.allTodos.count { it.projectId == projectId && it.columnId == columnId }
            repository.createTodo(projectId, columnId, title, sortOrder, labelIds = labelIds, dueDate = dueDate)
        }
    }

    /** Tarea con día desde el calendario: va a la columna "To-do" del proyecto (o la primera). */
    fun addScheduledTask(projectId: String, title: String, labelIds: List<String>, dueDate: String?) {
        val project = uiState.value.projects.find { it.id == projectId } ?: return
        val columns = parseColumns(project.columns)
        val columnId = todoColumnId(columns) ?: columns.firstOrNull()?.id ?: return
        addTaskToColumnWithLabels(projectId, columnId, title, labelIds, dueDate)
    }

    suspend fun createLabelAndGetId(projectId: String, name: String, color: String): String {
        val sortOrder = uiState.value.allLabels.count { it.projectId == projectId }
        return repository.createLabel(projectId, name, color, sortOrder)
    }

    /** Backlog → primera columna del tablero de su propio proyecto. */
    fun promote(todo: TodoEntity) {
        viewModelScope.launch {
            val project = uiState.value.projects.find { it.id == todo.projectId }
            val columns = project?.let { parseColumns(it.columns) } ?: DEFAULT_COLUMNS
            val target = todoColumnId(columns) ?: return@launch
            val sortOrder = uiState.value.allTodos.count { it.projectId == todo.projectId && it.columnId == target }
            repository.moveTodo(todo.id, target, sortOrder)
        }
    }

    /** Tablero → backlog de su propio proyecto, por delante de lo que ya esperaba (como un drop en una lista). */
    fun sendToBacklog(todo: TodoEntity) {
        viewModelScope.launch {
            val waiting = uiState.value.allTodos.filter { it.projectId == todo.projectId && it.columnId == BACKLOG_COLUMN.id }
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

    fun restoreTodo(todo: TodoEntity) {
        viewModelScope.launch { repository.restoreTodo(todo) }
    }

    fun createLabelAndGetIdAsync(projectId: String, name: String, color: String) {
        viewModelScope.launch { createLabelAndGetId(projectId, name, color) }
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

    fun moveTaskValidated(todo: TodoEntity, columnId: String) {
        viewModelScope.launch {
            val project = uiState.value.projects.find { it.id == todo.projectId } ?: return@launch
            val columns = parseColumns(project.columns)
            if (columns.none { it.id == columnId }) return@launch
            val sortOrder = uiState.value.allTodos.count { it.projectId == todo.projectId && it.columnId == columnId }
            repository.moveTodo(todo.id, columnId, sortOrder)
        }
    }
}
