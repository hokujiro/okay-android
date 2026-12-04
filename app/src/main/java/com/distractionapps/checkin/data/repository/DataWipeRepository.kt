package com.distractionapps.checkin.data.repository

import androidx.room.withTransaction
import com.distractionapps.checkin.data.db.CheckinDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Spec (account/wipeLocalData.ts): la copia local de una cuenta borrada no debe quedarse aquí
 * para colarse en la siguiente que inicie sesión en este dispositivo. Hijos antes que padres
 * (orden inverso a los niveles de sync); `home_sections` se conserva — es sólo layout de
 * pantalla, no un dato de la cuenta.
 */
@Singleton
class DataWipeRepository @Inject constructor(
    private val database: CheckinDatabase,
    private val alarmRepository: AlarmRepository,
) {
    suspend fun wipeLocalData() = withContext(Dispatchers.IO) {
        alarmRepository.silenceAllAlarms()
        database.withTransaction {
            val db = database.openHelper.writableDatabase
            for (table in TABLES_CHILDREN_FIRST) db.execSQL("DELETE FROM $table")
            db.execSQL("DELETE FROM sync_state")
        }
    }

    companion object {
        // Inverso a los niveles de SyncTables: hijos antes que padres.
        private val TABLES_CHILDREN_FIRST = listOf(
            "routine_task_logs", "note_folder_items", "note_folders",
            "routine_logs", "timer_runs", "checkin_answers", "rule_item_logs",
            "routine_tasks", "checkin_presets", "checkin_sessions", "day_comments", "rule_items", "alarms", "productivity_entries",
            "project_labels", "project_notes", "todos", "social_logs",
            "timers", "routines", "checkin_questions", "rule_sheets", "checkin_categories", "note_tags", "day_captions", "productivity_metrics",
            "projects", "social_contacts",
        )
    }
}
