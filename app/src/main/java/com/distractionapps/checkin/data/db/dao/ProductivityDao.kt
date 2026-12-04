package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.distractionapps.checkin.data.db.entity.ProductivityEntryEntity
import com.distractionapps.checkin.data.db.entity.ProductivityMetricEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductivityDao {
    @Query("SELECT * FROM productivity_metrics WHERE deleted = 0 ORDER BY sortOrder ASC")
    fun observeMetrics(): Flow<List<ProductivityMetricEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMetric(entity: ProductivityMetricEntity)

    @Query("UPDATE productivity_metrics SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteMetric(id: String, updatedAt: String)

    @Query("SELECT * FROM productivity_entries WHERE metricId = :metricId AND date BETWEEN :fromDate AND :toDate AND deleted = 0")
    fun observeEntriesInRange(metricId: String, fromDate: String, toDate: String): Flow<List<ProductivityEntryEntity>>

    @Query("SELECT * FROM productivity_entries WHERE metricId = :metricId AND date = :date LIMIT 1")
    suspend fun findEntryForDate(metricId: String, date: String): ProductivityEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entity: ProductivityEntryEntity)

    // --- Fase 3 (sync) ---
    @Query("SELECT * FROM productivity_metrics WHERE updatedAt > :cursor")
    suspend fun getMetricsChangedSince(cursor: String): List<ProductivityMetricEntity>

    @Query("SELECT * FROM productivity_metrics WHERE id IN (:ids)")
    suspend fun getMetricsByIds(ids: List<String>): List<ProductivityMetricEntity>

    @Query("SELECT * FROM productivity_entries WHERE updatedAt > :cursor")
    suspend fun getEntriesChangedSince(cursor: String): List<ProductivityEntryEntity>

    @Query("SELECT * FROM productivity_entries WHERE id IN (:ids)")
    suspend fun getEntriesByIds(ids: List<String>): List<ProductivityEntryEntity>
}
