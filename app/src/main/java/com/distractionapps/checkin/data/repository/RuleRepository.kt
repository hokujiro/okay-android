package com.distractionapps.checkin.data.repository

import com.distractionapps.checkin.data.db.dao.RulesDao
import com.distractionapps.checkin.data.db.entity.RuleItemEntity
import com.distractionapps.checkin.data.db.entity.RuleItemLogEntity
import com.distractionapps.checkin.data.db.entity.RuleSheetEntity
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.domain.time.newId
import com.distractionapps.checkin.domain.time.nowIso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** El valor de intensidad de un item de regla va de 1 a RULE_MAX_INTENSITY. */
const val RULE_MAX_INTENSITY = 5

@Singleton
class RuleRepository @Inject constructor(private val dao: RulesDao) {

    fun observeSheets(): Flow<List<RuleSheetEntity>> = dao.observeSheets()

    fun observeSheet(id: String): Flow<RuleSheetEntity?> = dao.observeSheet(id)

    fun observeItems(sheetId: String): Flow<List<RuleItemEntity>> = dao.observeItems(sheetId)

    fun observeLogsInRange(itemId: String, fromDate: String, toDate: String): Flow<List<RuleItemLogEntity>> =
        dao.observeLogsInRange(itemId, fromDate, toDate)

    suspend fun createSheet(name: String, icon: String = ""): String {
        val id = newId()
        dao.upsertSheet(RuleSheetEntity(id = id, name = name, icon = icon, updatedAt = nowIso()))
        return id
    }

    suspend fun renameSheet(sheet: RuleSheetEntity, name: String) {
        dao.upsertSheet(sheet.copy(name = name, updatedAt = nowIso()))
    }

    suspend fun removeSheet(sheet: RuleSheetEntity) {
        dao.upsertSheet(sheet.copy(deleted = true, updatedAt = nowIso()))
    }

    suspend fun setPinned(sheet: RuleSheetEntity, pinned: Boolean) {
        dao.upsertSheet(sheet.copy(pinnedAt = if (pinned) nowIso() else null, updatedAt = nowIso()))
    }

    suspend fun setSortOrder(sheet: RuleSheetEntity, sortOrder: Int) {
        dao.upsertSheet(sheet.copy(sortOrder = sortOrder, updatedAt = nowIso()))
    }

    suspend fun countLiveItems(sheetId: String): Int = dao.observeItems(sheetId).first().size

    suspend fun addItem(sheetId: String, text: String, sortOrder: Int): String {
        val id = newId()
        dao.upsertItem(RuleItemEntity(id = id, sheetId = sheetId, text = text, sortOrder = sortOrder, updatedAt = nowIso()))
        return id
    }

    suspend fun updateItem(item: RuleItemEntity, text: String) {
        dao.upsertItem(item.copy(text = text, updatedAt = nowIso()))
    }

    suspend fun removeItem(item: RuleItemEntity) {
        dao.upsertItem(item.copy(deleted = true, updatedAt = nowIso()))
    }

    /** Upsert por fecha+item: reentrar un día actualiza en vez de duplicar. */
    suspend fun setIntensity(itemId: String, intensity: Int, date: String = dateKey()) {
        val now = nowIso()
        val existing = dao.findLogForDate(itemId, date)
        val entity = existing?.copy(intensity = intensity, deleted = false, updatedAt = now)
            ?: RuleItemLogEntity(id = newId(), itemId = itemId, date = date, intensity = intensity, updatedAt = now)
        dao.upsertLog(entity)
    }

    suspend fun getIntensityForDate(itemId: String, date: String = dateKey()): Int? =
        dao.findLogForDate(itemId, date)?.takeUnless { it.deleted }?.intensity

    suspend fun clearIntensity(itemId: String, date: String = dateKey()) {
        val existing = dao.findLogForDate(itemId, date) ?: return
        dao.softDeleteLog(existing.id, nowIso())
    }
}
