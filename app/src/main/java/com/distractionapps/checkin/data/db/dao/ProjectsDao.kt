package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.data.db.entity.ProjectNoteEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectsDao {
    @Query("SELECT * FROM projects WHERE deleted = 0 ORDER BY sortOrder ASC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeProject(id: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProject(id: String): ProjectEntity?

    @Query("SELECT * FROM projects WHERE deleted = 0")
    suspend fun getAllActive(): List<ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: ProjectEntity)

    @Query("UPDATE projects SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: String, sortOrder: Int, updatedAt: String)

    @Query("SELECT * FROM project_labels WHERE projectId = :projectId AND deleted = 0 ORDER BY sortOrder ASC")
    fun observeLabels(projectId: String): Flow<List<ProjectLabelEntity>>

    @Query("SELECT * FROM project_labels WHERE deleted = 0 ORDER BY sortOrder ASC")
    fun observeAllLabels(): Flow<List<ProjectLabelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLabel(entity: ProjectLabelEntity)

    @Query("SELECT * FROM project_notes WHERE projectId IS :projectId AND deleted = 0 ORDER BY sortOrder ASC")
    fun observeNotes(projectId: String?): Flow<List<ProjectNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(entity: ProjectNoteEntity)

    @Query("SELECT * FROM todos WHERE projectId = :projectId AND deleted = 0 ORDER BY sortOrder ASC")
    suspend fun getLiveTodosForProject(projectId: String): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE projectId IS :projectId AND deleted = 0 ORDER BY sortOrder ASC")
    fun observeTodos(projectId: String?): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE deleted = 0")
    fun observeAllTodos(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE deleted = 0 AND dueDate IS NOT NULL")
    fun observeScheduledTodos(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun getTodo(id: String): TodoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodo(entity: TodoEntity)

    @Query(
        "UPDATE todos SET deleted = 1, updatedAt = :updatedAt " +
            "WHERE projectId = :projectId AND completedAt IS NULL",
    )
    suspend fun softDeleteUnfinishedTasks(projectId: String, updatedAt: String)

    @Query("SELECT * FROM todos WHERE completedAt IS NOT NULL AND completedAt BETWEEN :fromIso AND :toIso AND deleted = 0 ORDER BY completedAt DESC")
    suspend fun getCompletedInRange(fromIso: String, toIso: String): List<TodoEntity>

    /** Productividad: tareas de proyecto terminadas este mes o con fecha en él. */
    @Query(
        "SELECT * FROM todos WHERE deleted = 0 AND projectId IS NOT NULL AND " +
            "((completedAt >= :first AND completedAt < :nextMonth) OR (dueDate BETWEEN :first AND :last))",
    )
    fun observeTodosForMonth(first: String, last: String, nextMonth: String): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE dueDate = :date AND completedAt IS NULL AND deleted = 0 AND columnId != 'backlog'")
    suspend fun getTodosDueOn(date: String): List<TodoEntity>

    // Sync support (sin filtro deleted).
    @Query("SELECT * FROM projects WHERE updatedAt > :since ORDER BY updatedAt ASC")
    suspend fun getProjectsChangedSince(since: String): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id IN (:ids)")
    suspend fun getProjectsByIds(ids: List<String>): List<ProjectEntity>

    @Query("SELECT * FROM project_notes WHERE updatedAt > :since ORDER BY updatedAt ASC")
    suspend fun getNotesChangedSince(since: String): List<ProjectNoteEntity>

    @Query("SELECT * FROM project_notes WHERE id IN (:ids)")
    suspend fun getNotesByIds(ids: List<String>): List<ProjectNoteEntity>

    @Query("SELECT * FROM project_labels WHERE updatedAt > :since ORDER BY updatedAt ASC")
    suspend fun getLabelsChangedSince(since: String): List<ProjectLabelEntity>

    @Query("SELECT * FROM project_labels WHERE id IN (:ids)")
    suspend fun getLabelsByIds(ids: List<String>): List<ProjectLabelEntity>

    @Query("SELECT * FROM todos WHERE updatedAt > :since ORDER BY updatedAt ASC")
    suspend fun getTodosChangedSince(since: String): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE id IN (:ids)")
    suspend fun getTodosByIds(ids: List<String>): List<TodoEntity>
}
