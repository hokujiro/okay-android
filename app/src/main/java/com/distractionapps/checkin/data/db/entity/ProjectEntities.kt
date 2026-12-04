package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Spec §1/§9 (schema.ts: projects). `columns` = JSON de [{id,name}]. */
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "",
    val color: String? = null,
    val sortOrder: Int = 0,
    val columns: String,
    val updatedAt: String,
    val deleted: Boolean = false,
)

/** projectId null = nota del tablero "Todos". */
@Entity(tableName = "project_notes", indices = [Index("projectId")])
data class ProjectNoteEntity(
    @PrimaryKey val id: String,
    val projectId: String?,
    val folder: String? = null,
    val title: String = "",
    val body: String = "",
    val sortOrder: Int = 0,
    val updatedAt: String,
    val deleted: Boolean = false,
)

@Entity(tableName = "project_labels", indices = [Index("projectId")])
data class ProjectLabelEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val color: String,
    val sortOrder: Int = 0,
    val updatedAt: String,
    val deleted: Boolean = false,
)

/** projectId null = tarea del tablero "Todos". columnId es texto libre (nunca FK real). */
@Entity(tableName = "todos", indices = [Index("projectId"), Index("columnId")])
data class TodoEntity(
    @PrimaryKey val id: String,
    val projectId: String?,
    val columnId: String,
    val title: String,
    val labelIds: String? = null,
    val color: String? = null,
    val completedAt: String? = null,
    val dueDate: String? = null,
    val note: String? = null,
    val sortOrder: Int = 0,
    /** Hora local de creación; null en tareas sincronizadas antes de existir la columna. */
    val createdAt: String? = null,
    val updatedAt: String,
    val deleted: Boolean = false,
)
