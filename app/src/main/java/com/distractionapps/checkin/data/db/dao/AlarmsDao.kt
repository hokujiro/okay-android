package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.distractionapps.checkin.data.db.entity.AlarmEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: AlarmEntity)

    @Update
    suspend fun update(alarm: AlarmEntity)

    @Query("SELECT * FROM alarms WHERE deleted = 0 ORDER BY time ASC")
    fun observeAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE deleted = 0 AND enabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarm(id: String): AlarmEntity?

    @Query("SELECT * FROM alarms WHERE routineId = :routineId AND deleted = 0")
    fun observeAlarmsForRoutine(routineId: String): Flow<List<AlarmEntity>>

    // --- Fase 3 (sync) ---
    @Query("SELECT * FROM alarms WHERE updatedAt > :cursor")
    suspend fun getAlarmsChangedSince(cursor: String): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id IN (:ids)")
    suspend fun getAlarmsByIds(ids: List<String>): List<AlarmEntity>
}
