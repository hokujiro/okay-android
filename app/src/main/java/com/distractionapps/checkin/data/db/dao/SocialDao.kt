package com.distractionapps.checkin.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.distractionapps.checkin.data.db.entity.SocialContactEntity
import com.distractionapps.checkin.data.db.entity.SocialLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SocialDao {
    @Query("SELECT * FROM social_contacts WHERE active = 1 AND deleted = 0 ORDER BY sortOrder ASC")
    fun observeContacts(): Flow<List<SocialContactEntity>>

    @Query("SELECT * FROM social_contacts WHERE id = :id")
    fun observeContact(id: String): Flow<SocialContactEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContact(entity: SocialContactEntity)

    @Query("SELECT * FROM social_logs WHERE contactId = :contactId AND date = :date AND deleted = 0 LIMIT 1")
    suspend fun findLogOn(contactId: String, date: String): SocialLogEntity?

    @Query("SELECT * FROM social_logs WHERE contactId = :contactId AND date = :date LIMIT 1")
    suspend fun findLogOnIncludingDeleted(contactId: String, date: String): SocialLogEntity?

    @Query("SELECT * FROM social_logs WHERE contactId = :contactId AND date BETWEEN :fromDate AND :toDate AND deleted = 0")
    fun observeLogsInRange(contactId: String, fromDate: String, toDate: String): Flow<List<SocialLogEntity>>

    /** Cuántas veces has quedado con cada persona (las que tienen alguna). */
    @Query("SELECT contactId, COUNT(*) AS times FROM social_logs WHERE deleted = 0 GROUP BY contactId")
    fun observeMeetCounts(): Flow<List<ContactMeetCount>>

    @Query("SELECT * FROM social_logs WHERE date BETWEEN :fromDate AND :toDate AND deleted = 0")
    fun observeAllLogsInRange(fromDate: String, toDate: String): Flow<List<SocialLogEntity>>

    @Query("SELECT * FROM social_logs WHERE date BETWEEN :fromDate AND :toDate AND deleted = 0")
    suspend fun getLogsInRange(fromDate: String, toDate: String): List<SocialLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(entity: SocialLogEntity)

    // Sync support (sin filtro deleted).
    @Query("SELECT * FROM social_contacts WHERE updatedAt > :since ORDER BY updatedAt ASC")
    suspend fun getContactsChangedSince(since: String): List<SocialContactEntity>

    @Query("SELECT * FROM social_contacts WHERE id IN (:ids)")
    suspend fun getContactsByIds(ids: List<String>): List<SocialContactEntity>

    @Query("SELECT * FROM social_logs WHERE updatedAt > :since ORDER BY updatedAt ASC")
    suspend fun getLogsChangedSince(since: String): List<SocialLogEntity>

    @Query("SELECT * FROM social_logs WHERE id IN (:ids)")
    suspend fun getLogsByIds(ids: List<String>): List<SocialLogEntity>
}

data class ContactMeetCount(val contactId: String, val times: Int)
