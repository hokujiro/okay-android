package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.distractionapps.checkin.data.db.entity.DayCaptionEntity
import com.distractionapps.checkin.data.db.entity.DayCommentEntity
import com.distractionapps.checkin.data.db.entity.NoteFolderEntity
import com.distractionapps.checkin.data.db.entity.NoteFolderItemEntity
import com.distractionapps.checkin.data.db.entity.NoteTagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotesDao {
    @Query("SELECT * FROM day_comments WHERE date BETWEEN :fromDate AND :toDate AND deleted = 0 ORDER BY date ASC, sortOrder ASC")
    fun observeCommentsInRange(fromDate: String, toDate: String): Flow<List<DayCommentEntity>>

    @Query("SELECT * FROM day_comments WHERE date BETWEEN :fromDate AND :toDate AND deleted = 0 ORDER BY date ASC, sortOrder ASC")
    suspend fun getCommentsInRange(fromDate: String, toDate: String): List<DayCommentEntity>

    @Query("SELECT * FROM day_comments WHERE date = :date AND deleted = 0 ORDER BY sortOrder ASC, id ASC")
    suspend fun getLiveCommentsForDate(date: String): List<DayCommentEntity>

    @Query("SELECT MAX(sortOrder) FROM day_comments WHERE date = :date")
    suspend fun maxSortOrderForDate(date: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertComment(entity: DayCommentEntity)

    @Query("UPDATE day_comments SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteComment(id: String, updatedAt: String)

    @Query("SELECT * FROM day_captions WHERE date = :date AND deleted = 0 LIMIT 1")
    suspend fun getCaptionForDate(date: String): DayCaptionEntity?

    @Query("SELECT * FROM day_captions WHERE date BETWEEN :fromDate AND :toDate AND deleted = 0")
    fun observeCaptionsInRange(fromDate: String, toDate: String): Flow<List<DayCaptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCaption(entity: DayCaptionEntity)

    @Query("SELECT * FROM note_tags WHERE deleted = 0 ORDER BY sortOrder ASC")
    fun observeTags(): Flow<List<NoteTagEntity>>

    @Query("SELECT * FROM note_tags WHERE deleted = 0")
    suspend fun getLiveTags(): List<NoteTagEntity>

    @Query("SELECT MAX(sortOrder) FROM note_tags")
    suspend fun maxTagSortOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTag(entity: NoteTagEntity)

    @Query("UPDATE note_tags SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteTag(id: String, updatedAt: String)

    @Query("SELECT * FROM note_folders WHERE deleted = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeFolders(): Flow<List<NoteFolderEntity>>

    @Query("SELECT * FROM note_folders WHERE deleted = 0")
    suspend fun getLiveFolders(): List<NoteFolderEntity>

    @Query("SELECT MAX(sortOrder) FROM note_folders")
    suspend fun maxFolderSortOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(entity: NoteFolderEntity)

    @Query("UPDATE note_folders SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameFolder(id: String, name: String, updatedAt: String)

    @Query("UPDATE note_folders SET deleted = 1, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun softDeleteFolders(ids: List<String>, updatedAt: String)

    /** Las notas archivadas en alguna carpeta, sin las borradas (su enlace puede quedar huérfano). */
    @Query(
        "SELECT c.* FROM day_comments c WHERE c.deleted = 0 AND c.id IN " +
            "(SELECT noteId FROM note_folder_items WHERE deleted = 0) ORDER BY c.date DESC, c.sortOrder ASC",
    )
    fun observeFiledNotes(): Flow<List<DayCommentEntity>>

    @Query("SELECT * FROM note_folder_items WHERE deleted = 0")
    fun observeFolderItems(): Flow<List<NoteFolderItemEntity>>

    @Query("SELECT * FROM note_folder_items WHERE noteId = :noteId AND folderId = :folderId")
    suspend fun getFolderItems(noteId: String, folderId: String): List<NoteFolderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolderItem(entity: NoteFolderItemEntity)

    @Query("UPDATE note_folder_items SET deleted = 1, updatedAt = :updatedAt WHERE folderId IN (:folderIds) AND deleted = 0")
    suspend fun softDeleteItemsInFolders(folderIds: List<String>, updatedAt: String)

    // --- Fase 3 (sync) ---
    @Query("SELECT * FROM note_folders WHERE updatedAt > :cursor")
    suspend fun getFoldersChangedSince(cursor: String): List<NoteFolderEntity>

    @Query("SELECT * FROM note_folders WHERE id IN (:ids)")
    suspend fun getFoldersByIds(ids: List<String>): List<NoteFolderEntity>

    @Query("SELECT * FROM note_folder_items WHERE updatedAt > :cursor")
    suspend fun getFolderItemsChangedSince(cursor: String): List<NoteFolderItemEntity>

    @Query("SELECT * FROM note_folder_items WHERE id IN (:ids)")
    suspend fun getFolderItemsByIds(ids: List<String>): List<NoteFolderItemEntity>

    @Query("SELECT * FROM day_comments WHERE updatedAt > :cursor")
    suspend fun getCommentsChangedSince(cursor: String): List<DayCommentEntity>

    @Query("SELECT * FROM day_comments WHERE id IN (:ids)")
    suspend fun getCommentsByIds(ids: List<String>): List<DayCommentEntity>

    @Query("SELECT * FROM day_captions WHERE updatedAt > :cursor")
    suspend fun getCaptionsChangedSince(cursor: String): List<DayCaptionEntity>

    @Query("SELECT * FROM day_captions WHERE id IN (:ids)")
    suspend fun getCaptionsByIds(ids: List<String>): List<DayCaptionEntity>

    @Query("SELECT * FROM note_tags WHERE updatedAt > :cursor")
    suspend fun getTagsChangedSince(cursor: String): List<NoteTagEntity>

    @Query("SELECT * FROM note_tags WHERE id IN (:ids)")
    suspend fun getTagsByIds(ids: List<String>): List<NoteTagEntity>
}
