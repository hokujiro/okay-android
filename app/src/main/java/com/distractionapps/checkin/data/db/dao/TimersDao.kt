package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.distractionapps.checkin.data.db.entity.TimerEntity
import com.distractionapps.checkin.data.db.entity.TimerRunEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimersDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimer(timer: TimerEntity)

    @Query("SELECT * FROM timers WHERE deleted = 0 ORDER BY sortOrder ASC")
    fun observeSavedTimers(): Flow<List<TimerEntity>>

    @Query("SELECT * FROM timers WHERE id = :id LIMIT 1")
    suspend fun getTimer(id: String): TimerEntity?

    @Update
    suspend fun updateTimer(timer: TimerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRun(run: TimerRunEntity)

    @Update
    suspend fun updateRun(run: TimerRunEntity)

    @Query("SELECT * FROM timer_runs WHERE id = :id LIMIT 1")
    suspend fun getRun(id: String): TimerRunEntity?

    @Query("SELECT * FROM timer_runs WHERE status IN ('running','paused') ORDER BY startedAt DESC")
    fun observeRunningRuns(): Flow<List<TimerRunEntity>>

    @Query("SELECT * FROM timer_runs WHERE status = 'running'")
    suspend fun getRunningRuns(): List<TimerRunEntity>

    // --- Fase 3 (sync) ---
    @Query("SELECT * FROM timers WHERE updatedAt > :cursor")
    suspend fun getTimersChangedSince(cursor: String): List<TimerEntity>

    @Query("SELECT * FROM timers WHERE id IN (:ids)")
    suspend fun getTimersByIds(ids: List<String>): List<TimerEntity>

    @Query("SELECT * FROM timer_runs WHERE updatedAt > :cursor")
    suspend fun getRunsChangedSince(cursor: String): List<TimerRunEntity>

    @Query("SELECT * FROM timer_runs WHERE id IN (:ids)")
    suspend fun getRunsByIds(ids: List<String>): List<TimerRunEntity>
}
