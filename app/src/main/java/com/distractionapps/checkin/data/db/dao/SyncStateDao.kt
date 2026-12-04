package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.distractionapps.checkin.data.db.entity.SyncStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_state WHERE tableName = :tableName LIMIT 1")
    suspend fun get(tableName: String): SyncStateEntity?

    @Query("SELECT * FROM sync_state")
    fun observeAll(): Flow<List<SyncStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: SyncStateEntity)

    @Query("SELECT COUNT(*) FROM sync_state WHERE lastPulledAt != ''")
    suspend fun countEverPulled(): Int

    @Query("DELETE FROM sync_state")
    suspend fun clear()
}
