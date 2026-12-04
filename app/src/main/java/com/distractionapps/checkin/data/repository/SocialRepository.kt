package com.distractionapps.checkin.data.repository

import com.distractionapps.checkin.data.db.dao.SocialDao
import com.distractionapps.checkin.data.db.entity.SocialContactEntity
import com.distractionapps.checkin.data.db.entity.SocialLogEntity
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.domain.time.newId
import com.distractionapps.checkin.domain.time.nowIso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Puerto directo de `features/social/repo.ts` — spec §9. */
@Singleton
class SocialRepository @Inject constructor(private val dao: SocialDao) {

    fun observeContacts(): Flow<List<SocialContactEntity>> = dao.observeContacts()

    fun observeContact(id: String): Flow<SocialContactEntity?> = dao.observeContact(id)

    fun observeLogsInRange(contactId: String, fromDate: String, toDate: String): Flow<List<SocialLogEntity>> =
        dao.observeLogsInRange(contactId, fromDate, toDate)

    suspend fun createContact(name: String, symbol: String, folder: String? = null): String {
        val id = newId()
        dao.upsertContact(SocialContactEntity(id = id, name = name, symbol = symbol, folder = folder?.trim()?.ifEmpty { null }, updatedAt = nowIso()))
        return id
    }

    suspend fun setContactFolder(contact: SocialContactEntity, folder: String?) {
        dao.upsertContact(contact.copy(folder = folder?.trim()?.ifEmpty { null }, updatedAt = nowIso()))
    }

    suspend fun renameContact(contact: SocialContactEntity, name: String, symbol: String) {
        dao.upsertContact(contact.copy(name = name, symbol = symbol, updatedAt = nowIso()))
    }

    suspend fun archiveContact(contact: SocialContactEntity) {
        dao.upsertContact(contact.copy(active = false, updatedAt = nowIso()))
    }

    /**
     * Soft-delete, no DELETE físico (para que sync pueda diferenciar por
     * updatedAt/deleted). Alternar off→on el mismo día revive la misma
     * fila/id (y pierde su nota) en vez de dejar un tombstone y crear otra.
     */
    suspend fun toggleMetOn(contactId: String, date: String) {
        val existing = dao.findLogOnIncludingDeleted(contactId, date)
        when {
            existing == null -> dao.upsertLog(SocialLogEntity(id = newId(), contactId = contactId, date = date, updatedAt = nowIso()))
            existing.deleted -> dao.upsertLog(existing.copy(deleted = false, note = null, updatedAt = nowIso()))
            else -> dao.upsertLog(existing.copy(deleted = true, updatedAt = nowIso()))
        }
    }

    suspend fun toggleTodayMet(contactId: String) = toggleMetOn(contactId, dateKey())

    /** Una nota vacía (trim) se guarda como null, no como "". */
    suspend fun setNoteOn(contactId: String, date: String, note: String) {
        val value = note.trim().ifEmpty { null }
        val existing = dao.findLogOnIncludingDeleted(contactId, date)
        if (existing != null) {
            dao.upsertLog(existing.copy(note = value, deleted = false, updatedAt = nowIso()))
        } else {
            dao.upsertLog(SocialLogEntity(id = newId(), contactId = contactId, date = date, note = value, updatedAt = nowIso()))
        }
    }

    suspend fun setTodayNote(contactId: String, note: String) = setNoteOn(contactId, dateKey(), note)

    fun observeMeetCounts(): Flow<Map<String, Int>> =
        dao.observeMeetCounts().map { rows -> rows.associate { it.contactId to it.times } }

    fun observeAllLogsInRange(fromDate: String, toDate: String): Flow<List<SocialLogEntity>> = dao.observeAllLogsInRange(fromDate, toDate)

    suspend fun getLogsInRange(fromDate: String, toDate: String): List<SocialLogEntity> = dao.getLogsInRange(fromDate, toDate)
}
