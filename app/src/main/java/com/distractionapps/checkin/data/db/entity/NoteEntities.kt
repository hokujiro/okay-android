package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Un día puede tener varias notas (no es único por fecha). sortOrder, no updatedAt, define el orden. */
@Entity(tableName = "day_comments", indices = [Index("date")])
data class DayCommentEntity(
    @PrimaryKey val id: String,
    val date: String,
    val title: String? = null,
    val comment: String,
    val sortOrder: Int = 0,
    val photoUris: String? = null,
    val updatedAt: String,
    val deleted: Boolean = false,
)

/** Línea corta junto al Log. Única por fecha, reescribir reemplaza. */
@Entity(tableName = "day_captions", indices = [Index("date", unique = true)])
data class DayCaptionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val caption: String,
    val updatedAt: String,
    val deleted: Boolean = false,
)

@Entity(tableName = "note_tags")
data class NoteTagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int = 0,
    val updatedAt: String,
    val deleted: Boolean = false,
)

/** Spec (note_folders): carpetas de notas, anidables (parentId null = primer nivel). */
@Entity(tableName = "note_folders")
data class NoteFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int = 0,
    val parentId: String? = null,
    val updatedAt: String,
    val deleted: Boolean = false,
)

/** Qué nota está en qué carpeta: una nota sigue en su día aunque esté en varias carpetas. */
@Entity(tableName = "note_folder_items", indices = [Index("folderId"), Index("noteId")])
data class NoteFolderItemEntity(
    @PrimaryKey val id: String,
    val noteId: String,
    val folderId: String,
    val updatedAt: String,
    val deleted: Boolean = false,
)
