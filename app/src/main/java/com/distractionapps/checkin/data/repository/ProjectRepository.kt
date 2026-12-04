package com.distractionapps.checkin.data.repository

import com.distractionapps.checkin.data.db.dao.ProjectsDao
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.data.db.entity.ProjectNoteEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.domain.projects.DEFAULT_COLUMNS
import com.distractionapps.checkin.domain.projects.ProjectColumn
import com.distractionapps.checkin.domain.projects.columnsToJson
import com.distractionapps.checkin.domain.projects.doneColumnId
import com.distractionapps.checkin.domain.projects.labelIdsToJson
import com.distractionapps.checkin.domain.projects.parseColumns
import com.distractionapps.checkin.domain.time.newId
import com.distractionapps.checkin.domain.time.nowIso
import com.distractionapps.checkin.ui.theme.ProjectColors
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Puerto directo de `features/projects/repo.ts` — spec §9. */
@Singleton
class ProjectRepository @Inject constructor(private val dao: ProjectsDao) {

    fun observeProjects(): Flow<List<ProjectEntity>> = dao.observeProjects()

    fun observeProject(id: String): Flow<ProjectEntity?> = dao.observeProject(id)

    fun observeLabels(projectId: String): Flow<List<ProjectLabelEntity>> = dao.observeLabels(projectId)

    fun observeAllLabels(): Flow<List<ProjectLabelEntity>> = dao.observeAllLabels()

    fun observeNotes(projectId: String?): Flow<List<ProjectNoteEntity>> = dao.observeNotes(projectId)

    fun observeTodos(projectId: String?): Flow<List<TodoEntity>> = dao.observeTodos(projectId)

    fun observeAllTodos(): Flow<List<TodoEntity>> = dao.observeAllTodos()

    fun observeScheduledTodos(): Flow<List<TodoEntity>> = dao.observeScheduledTodos()

    suspend fun createProject(name: String, icon: String, color: String? = null): String {
        val id = newId()
        dao.upsertProject(
            ProjectEntity(id = id, name = name, icon = icon, color = color, columns = columnsToJson(DEFAULT_COLUMNS), updatedAt = nowIso()),
        )
        return id
    }

    /**
     * Proyectos con un color vivo de la paleta antigua de etiquetas: el móvil los
     * oscurecía al pintarlos (projectTint) pero la web los pinta tal cual. Se
     * guardan con el tono oscuro de ProjectColors más cercano, para que se vean
     * igual en los dos sitios. Devuelve si cambió alguno (hay que sincronizar).
     */
    suspend fun darkenLegacyProjectColors(): Boolean {
        val now = nowIso()
        var changed = false
        dao.getAllActive().forEach { project ->
            val replacement = darkProjectColorFor(project.color) ?: return@forEach
            dao.upsertProject(project.copy(color = replacement, updatedAt = now))
            changed = true
        }
        return changed
    }

    /** Reescribe sortOrder 0..n-1 completo — evita empates parciales. */
    suspend fun reorderProjects(orderedIds: List<String>) {
        val updatedAt = nowIso()
        orderedIds.forEachIndexed { index, id -> dao.updateSortOrder(id, index, updatedAt) }
    }

    suspend fun renameProject(project: ProjectEntity, name: String, icon: String, color: String?) {
        dao.upsertProject(project.copy(name = name, icon = icon, color = color, updatedAt = nowIso()))
    }

    /** Soft-delete del proyecto y de sus tareas no completadas (las completadas quedan para el historial). */
    suspend fun removeProject(id: String) {
        val updatedAt = nowIso()
        dao.softDeleteUnfinishedTasks(id, updatedAt)
        dao.getProject(id)?.let { dao.upsertProject(it.copy(deleted = true, updatedAt = updatedAt)) }
    }

    suspend fun setColumns(project: ProjectEntity, columns: List<ProjectColumn>) {
        dao.upsertProject(project.copy(columns = columnsToJson(columns), updatedAt = nowIso()))
    }

    // --- Listas del tablero (spec ProjectBoardView.tsx: onAddColumn / onReorderColumns / onDeleteColumn) ---
    // Se relee el proyecto de la base para no pisar un cambio que llegase entre medias.

    suspend fun addColumn(projectId: String, name: String) {
        val project = dao.getProject(projectId) ?: return
        setColumns(project, parseColumns(project.columns) + ProjectColumn(newId(), name))
    }

    suspend fun renameColumn(projectId: String, columnId: String, name: String) {
        val project = dao.getProject(projectId) ?: return
        setColumns(project, parseColumns(project.columns).map { if (it.id == columnId) it.copy(name = name) else it })
    }

    suspend fun moveColumn(projectId: String, columnId: String, delta: Int) {
        val project = dao.getProject(projectId) ?: return
        val columns = parseColumns(project.columns).toMutableList()
        val from = columns.indexOfFirst { it.id == columnId }
        val to = from + delta
        if (from < 0 || to !in columns.indices) return
        columns.add(to, columns.removeAt(from))
        setColumns(project, columns)
    }

    /** Quita una lista; sus tarjetas no se pierden: pasan al final de la primera lista que queda. */
    suspend fun deleteColumn(projectId: String, columnId: String) {
        val project = dao.getProject(projectId) ?: return
        val columns = parseColumns(project.columns)
        if (columns.size <= 1) return
        val remaining = columns.filter { it.id != columnId }
        val fallback = remaining.first().id
        val todos = dao.getLiveTodosForProject(projectId)
        var base = todos.filter { it.columnId == fallback }.maxOfOrNull { it.sortOrder } ?: 0
        todos.filter { it.columnId == columnId }.sortedBy { it.sortOrder }.forEach { todo ->
            base += 1000
            moveTodo(todo.id, fallback, base)
        }
        setColumns(project, remaining)
    }

    suspend fun createLabel(projectId: String, name: String, color: String, sortOrder: Int): String {
        val id = newId()
        dao.upsertLabel(ProjectLabelEntity(id = id, projectId = projectId, name = name, color = color, sortOrder = sortOrder, updatedAt = nowIso()))
        return id
    }

    suspend fun updateLabel(label: ProjectLabelEntity, name: String, color: String) {
        dao.upsertLabel(label.copy(name = name, color = color, updatedAt = nowIso()))
    }

    suspend fun removeLabel(label: ProjectLabelEntity) {
        dao.upsertLabel(label.copy(deleted = true, updatedAt = nowIso()))
    }

    suspend fun createTodo(projectId: String?, columnId: String, title: String, sortOrder: Int, color: String? = null, labelIds: List<String> = emptyList(), dueDate: String? = null): String {
        val id = newId()
        dao.upsertTodo(
            TodoEntity(
                id = id, projectId = projectId, columnId = columnId, title = title, sortOrder = sortOrder, color = color,
                labelIds = if (labelIds.isEmpty()) null else labelIdsToJson(labelIds), dueDate = dueDate, createdAt = nowIso(), updatedAt = nowIso(),
            ),
        )
        return id
    }

    suspend fun updateTodoTitle(todo: TodoEntity, title: String) {
        dao.upsertTodo(todo.copy(title = title, updatedAt = nowIso()))
    }

    suspend fun setTodoDueDate(todo: TodoEntity, dueDate: String?) {
        dao.upsertTodo(todo.copy(dueDate = dueDate, updatedAt = nowIso()))
    }

    suspend fun setTodoColor(todo: TodoEntity, color: String?) {
        dao.upsertTodo(todo.copy(color = color, updatedAt = nowIso()))
    }

    suspend fun setTodoNote(todo: TodoEntity, note: String?) {
        dao.upsertTodo(todo.copy(note = note, updatedAt = nowIso()))
    }

    suspend fun setTodoLabels(todo: TodoEntity, labelIds: List<String>) {
        dao.upsertTodo(todo.copy(labelIds = labelIdsToJson(labelIds), updatedAt = nowIso()))
    }

    /**
     * Única función que debe tocar `completedAt`: todo gesto (mover columna,
     * checkbox, "mover a...") pasa por aquí. Reordenar dentro de "done"
     * conserva el sello original; salir de done lo limpia.
     */
    suspend fun moveTodo(id: String, columnId: String, sortOrder: Int) {
        val todo = dao.getTodo(id) ?: return
        val columns = todo.projectId?.let { dao.getProject(it)?.columns?.let(::parseColumns) } ?: DEFAULT_COLUMNS
        val completedAt = if (columnId == doneColumnId(columns)) (todo.completedAt ?: nowIso()) else null
        dao.upsertTodo(todo.copy(columnId = columnId, sortOrder = sortOrder, completedAt = completedAt, updatedAt = nowIso()))
    }

    suspend fun removeTodo(todo: TodoEntity) {
        dao.upsertTodo(todo.copy(deleted = true, updatedAt = nowIso()))
    }

    suspend fun restoreTodo(todo: TodoEntity) {
        dao.upsertTodo(todo.copy(deleted = false, updatedAt = nowIso()))
    }

    suspend fun createNote(projectId: String?, folder: String?, sortOrder: Int): String {
        val id = newId()
        dao.upsertNote(ProjectNoteEntity(id = id, projectId = projectId, folder = folder?.trim()?.ifEmpty { null }, sortOrder = sortOrder, updatedAt = nowIso()))
        return id
    }

    suspend fun updateNote(note: ProjectNoteEntity, title: String, body: String) {
        dao.upsertNote(note.copy(title = title, body = body, updatedAt = nowIso()))
    }

    suspend fun removeNote(note: ProjectNoteEntity) {
        dao.upsertNote(note.copy(deleted = true, updatedAt = nowIso()))
    }

    suspend fun getCompletedInRange(fromIso: String, toIso: String): List<TodoEntity> = dao.getCompletedInRange(fromIso, toIso)

    suspend fun getTodosDueOn(date: String): List<TodoEntity> = dao.getTodosDueOn(date)

    suspend fun getAllActiveProjects(): List<ProjectEntity> = dao.getAllActive()
}

/** El color oscuro de ProjectColors con el tono más cercano, o null si `hex` ya es oscuro o no se entiende. */
internal fun darkProjectColorFor(hex: String?): String? {
    val argb = hex?.let { runCatching { android.graphics.Color.parseColor(it) }.getOrNull() } ?: return null
    if (androidx.core.graphics.ColorUtils.calculateLuminance(argb) <= 0.08) return null
    fun hue(c: Int) = FloatArray(3).also { android.graphics.Color.colorToHSV(c, it) }[0]
    val target = hue(argb)
    return ProjectColors.minBy { candidate ->
        val d = kotlin.math.abs(hue(android.graphics.Color.parseColor(candidate)) - target)
        minOf(d, 360f - d)
    }
}
