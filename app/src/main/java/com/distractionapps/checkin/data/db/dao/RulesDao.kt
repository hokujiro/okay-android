package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.distractionapps.checkin.data.db.entity.RuleItemEntity
import com.distractionapps.checkin.data.db.entity.RuleItemLogEntity
import com.distractionapps.checkin.data.db.entity.RuleSheetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RulesDao {
    @Query("SELECT * FROM rule_sheets WHERE deleted = 0 ORDER BY sortOrder ASC")
    fun observeSheets(): Flow<List<RuleSheetEntity>>

    @Query("SELECT * FROM rule_sheets WHERE id = :id")
    fun observeSheet(id: String): Flow<RuleSheetEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSheet(entity: RuleSheetEntity)

    @Query("SELECT * FROM rule_items WHERE sheetId = :sheetId AND deleted = 0 ORDER BY sortOrder ASC")
    fun observeItems(sheetId: String): Flow<List<RuleItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(entity: RuleItemEntity)

    @Query("SELECT * FROM rule_item_logs WHERE itemId = :itemId AND date BETWEEN :fromDate AND :toDate AND deleted = 0")
    fun observeLogsInRange(itemId: String, fromDate: String, toDate: String): Flow<List<RuleItemLogEntity>>

    @Query("SELECT * FROM rule_item_logs WHERE itemId = :itemId AND date = :date LIMIT 1")
    suspend fun findLogForDate(itemId: String, date: String): RuleItemLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(entity: RuleItemLogEntity)

    @Query("UPDATE rule_item_logs SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteLog(id: String, updatedAt: String)

    // --- Fase 3 (sync) ---
    @Query("SELECT * FROM rule_sheets WHERE updatedAt > :cursor")
    suspend fun getSheetsChangedSince(cursor: String): List<RuleSheetEntity>

    @Query("SELECT * FROM rule_sheets WHERE id IN (:ids)")
    suspend fun getSheetsByIds(ids: List<String>): List<RuleSheetEntity>

    @Query("SELECT * FROM rule_items WHERE updatedAt > :cursor")
    suspend fun getItemsChangedSince(cursor: String): List<RuleItemEntity>

    @Query("SELECT * FROM rule_items WHERE id IN (:ids)")
    suspend fun getItemsByIds(ids: List<String>): List<RuleItemEntity>

    @Query("SELECT * FROM rule_item_logs WHERE updatedAt > :cursor")
    suspend fun getItemLogsChangedSince(cursor: String): List<RuleItemLogEntity>

    @Query("SELECT * FROM rule_item_logs WHERE id IN (:ids)")
    suspend fun getItemLogsByIds(ids: List<String>): List<RuleItemLogEntity>
}
