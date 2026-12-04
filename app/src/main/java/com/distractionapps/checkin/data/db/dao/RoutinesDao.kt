package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.distractionapps.checkin.data.db.entity.RoutineEntity
import com.distractionapps.checkin.data.db.entity.RoutineLogEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutinesDao {
    @Query("SELECT * FROM routines WHERE deleted = 0 AND active = 1 ORDER BY sortOrder ASC")
    fun observeActiveRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE deleted = 0 AND active = 0 ORDER BY sortOrder ASC")
    fun observeArchivedRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE id = :id")
    fun observeRoutine(id: String): Flow<RoutineEntity?>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getRoutine(id: String): RoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(entity: RoutineEntity)

    @Query("SELECT * FROM routine_tasks WHERE routineId = :routineId AND deleted = 0 ORDER BY sortOrder ASC")
    fun observeTasks(routineId: String): Flow<List<RoutineTaskEntity>>

    @Query("SELECT * FROM routine_tasks WHERE routineId = :routineId AND deleted = 0")
    suspend fun getLiveTasks(routineId: String): List<RoutineTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(entity: RoutineTaskEntity)

    @Query("SELECT * FROM routine_logs WHERE routineId = :routineId AND date BETWEEN :fromDate AND :toDate AND deleted = 0")
    fun observeLogsInRange(routineId: String, fromDate: String, toDate: String): Flow<List<RoutineLogEntity>>

    @Query("SELECT * FROM routine_logs WHERE routineId = :routineId AND date = :date LIMIT 1")
    suspend fun findLogForDate(routineId: String, date: String): RoutineLogEntity?

    @Query("SELECT * FROM routine_logs WHERE routineId = :routineId AND date = :date AND deleted = 0 LIMIT 1")
    fun observeLiveLogForDate(routineId: String, date: String): Flow<RoutineLogEntity?>

    @Query("SELECT * FROM routine_task_logs WHERE routineLogId = :logId AND deleted = 0")
    fun observeLiveTaskLogsForLog(logId: String): Flow<List<RoutineTaskLogEntity>>

    @Query("SELECT * FROM routine_logs WHERE id = :id")
    suspend fun getLog(id: String): RoutineLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(entity: RoutineLogEntity)

    @Query("UPDATE routine_logs SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteLog(id: String, updatedAt: String)

    @Query("SELECT * FROM routine_task_logs WHERE routineLogId = :logId")
    suspend fun getTaskLogsForLog(logId: String): List<RoutineTaskLogEntity>

    @Query("SELECT * FROM routine_task_logs WHERE routineLogId = :logId AND taskId = :taskId LIMIT 1")
    suspend fun findTaskLog(logId: String, taskId: String): RoutineTaskLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskLog(entity: RoutineTaskLogEntity)

    @Query("UPDATE routine_task_logs SET deleted = 1, updatedAt = :updatedAt WHERE routineLogId = :logId")
    suspend fun softDeleteAllTaskLogsForLog(logId: String, updatedAt: String)

    @Query(
        "SELECT rl.date as date, rl.status as status, r.name as routineName FROM routine_logs rl " +
            "JOIN routines r ON r.id = rl.routineId " +
            "WHERE rl.date BETWEEN :fromDate AND :toDate AND rl.deleted = 0 AND r.deleted = 0",
    )
    suspend fun getLogsWithRoutineNamesInRange(fromDate: String, toDate: String): List<RoutineLogWithName>

    @Query(
        "SELECT rl.id as logId, rl.date as date, rl.routineId as routineId, r.name as routineName, r.icon as routineIcon, rl.status as status " +
            "FROM routine_logs rl JOIN routines r ON r.id = rl.routineId " +
            "WHERE rl.date BETWEEN :fromDate AND :toDate AND rl.deleted = 0 AND r.deleted = 0",
    )
    suspend fun getLogsForMonthDetailed(fromDate: String, toDate: String): List<RoutineLogDetailed>

    // --- Fase 3 (sync): sin filtro `deleted`, los tombstones también se sincronizan. ---
    @Query("SELECT * FROM routines WHERE updatedAt > :cursor")
    suspend fun getRoutinesChangedSince(cursor: String): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE id IN (:ids)")
    suspend fun getRoutinesByIds(ids: List<String>): List<RoutineEntity>

    @Query("SELECT * FROM routine_tasks WHERE updatedAt > :cursor")
    suspend fun getTasksChangedSince(cursor: String): List<RoutineTaskEntity>

    @Query("SELECT * FROM routine_tasks WHERE id IN (:ids)")
    suspend fun getTasksByIds(ids: List<String>): List<RoutineTaskEntity>

    @Query("SELECT * FROM routine_logs WHERE updatedAt > :cursor")
    suspend fun getLogsChangedSince(cursor: String): List<RoutineLogEntity>

    @Query("SELECT * FROM routine_logs WHERE id IN (:ids)")
    suspend fun getLogsByIds(ids: List<String>): List<RoutineLogEntity>

    @Query("SELECT * FROM routine_task_logs WHERE updatedAt > :cursor")
    suspend fun getTaskLogsChangedSince(cursor: String): List<RoutineTaskLogEntity>

    @Query("SELECT * FROM routine_task_logs WHERE id IN (:ids)")
    suspend fun getTaskLogsByIds(ids: List<String>): List<RoutineTaskLogEntity>
}

data class RoutineLogWithName(val date: String, val status: String, val routineName: String)

data class RoutineLogDetailed(
    val logId: String,
    val date: String,
    val routineId: String,
    val routineName: String,
    val routineIcon: String,
    val status: String,
)
