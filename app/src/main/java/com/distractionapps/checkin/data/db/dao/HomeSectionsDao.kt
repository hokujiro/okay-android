package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.distractionapps.checkin.data.db.entity.HomeSectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeSectionsDao {
    @Query("SELECT * FROM home_sections ORDER BY sortOrder ASC")
    fun observeSections(): Flow<List<HomeSectionEntity>>

    @Query("SELECT COUNT(*) FROM home_sections")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<HomeSectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HomeSectionEntity)

    // --- Fase 3 (sync) ---
    @Query("SELECT * FROM home_sections WHERE updatedAt > :cursor")
    suspend fun getSectionsChangedSince(cursor: String): List<HomeSectionEntity>

    @Query("SELECT * FROM home_sections WHERE id IN (:ids)")
    suspend fun getSectionsByIds(ids: List<String>): List<HomeSectionEntity>
}
