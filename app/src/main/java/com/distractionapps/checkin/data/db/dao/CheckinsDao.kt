package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.distractionapps.checkin.data.db.entity.CheckinAnswerEntity
import com.distractionapps.checkin.data.db.entity.CheckinCategoryEntity
import com.distractionapps.checkin.data.db.entity.CheckinPresetEntity
import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity
import com.distractionapps.checkin.data.db.entity.CheckinSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckinsDao {
    @Query("SELECT * FROM checkin_categories WHERE deleted = 0 ORDER BY sortOrder ASC")
    fun observeCategories(): Flow<List<CheckinCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(entity: CheckinCategoryEntity)

    @Query("UPDATE checkin_questions SET categoryId = NULL, updatedAt = :updatedAt WHERE categoryId = :categoryId")
    suspend fun orphanQuestionsForCategory(categoryId: String, updatedAt: String)

    @Query("UPDATE checkin_categories SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteCategory(id: String, updatedAt: String)

    @Query("SELECT * FROM checkin_questions WHERE deleted = 0 ORDER BY sortOrder ASC")
    fun observeQuestions(): Flow<List<CheckinQuestionEntity>>

    @Query("SELECT * FROM checkin_questions WHERE id = :id")
    suspend fun getQuestion(id: String): CheckinQuestionEntity?

    @Query("SELECT * FROM checkin_questions WHERE questionKey = :questionKey LIMIT 1")
    suspend fun getQuestionByKey(questionKey: String): CheckinQuestionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestion(entity: CheckinQuestionEntity)

    @Query("UPDATE checkin_questions SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteQuestion(id: String, updatedAt: String)

    @Query("SELECT * FROM checkin_presets WHERE questionKey = :questionKey AND deleted = 0 ORDER BY sortOrder ASC")
    suspend fun getLivePresets(questionKey: String): List<CheckinPresetEntity>

    @Query("SELECT * FROM checkin_presets WHERE questionKey = :questionKey AND deleted = 0 ORDER BY sortOrder ASC")
    fun observeLivePresets(questionKey: String): Flow<List<CheckinPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(entity: CheckinPresetEntity)

    @Query("UPDATE checkin_presets SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeletePreset(id: String, updatedAt: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(entity: CheckinSessionEntity)

    @Query(
        "SELECT * FROM checkin_sessions WHERE deleted = 0 AND answeredAt BETWEEN :fromIso AND :toIso ORDER BY answeredAt ASC",
    )
    fun observeSessionsInRange(fromIso: String, toIso: String): Flow<List<CheckinSessionEntity>>

    @Query(
        "SELECT * FROM checkin_sessions WHERE deleted = 0 AND answeredAt BETWEEN :fromIso AND :toIso ORDER BY answeredAt ASC",
    )
    suspend fun getSessionsInRange(fromIso: String, toIso: String): List<CheckinSessionEntity>

    @Query("SELECT * FROM checkin_answers WHERE sessionId = :sessionId AND deleted = 0")
    suspend fun getLiveAnswersForSession(sessionId: String): List<CheckinAnswerEntity>

    @Query(
        "SELECT * FROM checkin_answers WHERE questionKey = :questionKey AND deleted = 0 " +
            "AND sessionId IN (SELECT id FROM checkin_sessions WHERE deleted = 0 AND answeredAt BETWEEN :fromIso AND :toIso) " +
            "ORDER BY createdAt ASC",
    )
    suspend fun getAnswersForQuestionInRange(questionKey: String, fromIso: String, toIso: String): List<CheckinAnswerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnswer(entity: CheckinAnswerEntity)

    @Query("SELECT * FROM checkin_answers WHERE id = :id")
    suspend fun getAnswer(id: String): CheckinAnswerEntity?

    @Query("SELECT * FROM checkin_answers WHERE questionKey = :questionKey AND deleted = 0 ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLastAnswerForQuestion(questionKey: String): CheckinAnswerEntity?

    @Query("UPDATE checkin_answers SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteAnswer(id: String, updatedAt: String)

    // --- Fase 3 (sync) ---
    @Query("SELECT * FROM checkin_categories WHERE updatedAt > :cursor")
    suspend fun getCategoriesChangedSince(cursor: String): List<CheckinCategoryEntity>

    @Query("SELECT * FROM checkin_categories WHERE id IN (:ids)")
    suspend fun getCategoriesByIds(ids: List<String>): List<CheckinCategoryEntity>

    @Query("SELECT * FROM checkin_questions WHERE updatedAt > :cursor")
    suspend fun getQuestionsChangedSince(cursor: String): List<CheckinQuestionEntity>

    @Query("SELECT * FROM checkin_questions WHERE id IN (:ids)")
    suspend fun getQuestionsByIds(ids: List<String>): List<CheckinQuestionEntity>

    @Query("SELECT * FROM checkin_questions WHERE questionKey IN (:keys)")
    suspend fun getQuestionsByKeys(keys: List<String>): List<CheckinQuestionEntity>

    @Query("UPDATE checkin_questions SET id = :newId WHERE id = :oldId")
    suspend fun renameQuestionId(oldId: String, newId: String)

    @Query("SELECT * FROM checkin_presets WHERE updatedAt > :cursor")
    suspend fun getPresetsChangedSince(cursor: String): List<CheckinPresetEntity>

    @Query("SELECT * FROM checkin_presets WHERE id IN (:ids)")
    suspend fun getPresetsByIds(ids: List<String>): List<CheckinPresetEntity>

    @Query("SELECT * FROM checkin_sessions WHERE updatedAt > :cursor")
    suspend fun getSessionsChangedSince(cursor: String): List<CheckinSessionEntity>

    @Query("SELECT * FROM checkin_sessions WHERE id IN (:ids)")
    suspend fun getSessionsByIds(ids: List<String>): List<CheckinSessionEntity>

    @Query("SELECT * FROM checkin_answers WHERE updatedAt > :cursor")
    suspend fun getAnswersChangedSince(cursor: String): List<CheckinAnswerEntity>

    @Query("SELECT * FROM checkin_answers WHERE id IN (:ids)")
    suspend fun getAnswersByIds(ids: List<String>): List<CheckinAnswerEntity>
}
