package com.distractionapps.checkin.data.sync

import com.distractionapps.checkin.data.sync.adapters.AlarmAdapter
import com.distractionapps.checkin.data.sync.adapters.CheckinAnswerAdapter
import com.distractionapps.checkin.data.sync.adapters.CheckinCategoryAdapter
import com.distractionapps.checkin.data.sync.adapters.CheckinPresetAdapter
import com.distractionapps.checkin.data.sync.adapters.CheckinQuestionAdapter
import com.distractionapps.checkin.data.sync.adapters.CheckinSessionAdapter
import com.distractionapps.checkin.data.sync.adapters.DayCaptionAdapter
import com.distractionapps.checkin.data.sync.adapters.DayCommentAdapter
import com.distractionapps.checkin.data.sync.adapters.HomeSectionAdapter
import com.distractionapps.checkin.data.sync.adapters.NoteFolderAdapter
import com.distractionapps.checkin.data.sync.adapters.NoteFolderItemAdapter
import com.distractionapps.checkin.data.sync.adapters.NoteTagAdapter
import com.distractionapps.checkin.data.sync.adapters.ProductivityEntryAdapter
import com.distractionapps.checkin.data.sync.adapters.ProductivityMetricAdapter
import com.distractionapps.checkin.data.sync.adapters.ProjectAdapter
import com.distractionapps.checkin.data.sync.adapters.ProjectLabelAdapter
import com.distractionapps.checkin.data.sync.adapters.ProjectNoteAdapter
import com.distractionapps.checkin.data.sync.adapters.RoutineAdapter
import com.distractionapps.checkin.data.sync.adapters.RoutineLogAdapter
import com.distractionapps.checkin.data.sync.adapters.RoutineTaskAdapter
import com.distractionapps.checkin.data.sync.adapters.RoutineTaskLogAdapter
import com.distractionapps.checkin.data.sync.adapters.RuleItemAdapter
import com.distractionapps.checkin.data.sync.adapters.RuleItemLogAdapter
import com.distractionapps.checkin.data.sync.adapters.RuleSheetAdapter
import com.distractionapps.checkin.data.sync.adapters.SocialContactAdapter
import com.distractionapps.checkin.data.sync.adapters.SocialLogAdapter
import com.distractionapps.checkin.data.sync.adapters.TimerAdapter
import com.distractionapps.checkin.data.sync.adapters.TimerRunAdapter
import com.distractionapps.checkin.data.sync.adapters.TodoAdapter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Spec (sync/tables.ts): niveles en orden de dependencia (cada tabla de un nivel sincroniza
 * push+pull antes de que empiece el siguiente). Fase 4 añade `projects`, `project_labels`,
 * `project_notes`, `todos`, `social_contacts`, `social_logs`.
 */
@Singleton
class SyncTables @Inject constructor(
    routineAdapter: RoutineAdapter,
    routineTaskAdapter: RoutineTaskAdapter,
    routineLogAdapter: RoutineLogAdapter,
    routineTaskLogAdapter: RoutineTaskLogAdapter,
    ruleSheetAdapter: RuleSheetAdapter,
    ruleItemAdapter: RuleItemAdapter,
    ruleItemLogAdapter: RuleItemLogAdapter,
    checkinCategoryAdapter: CheckinCategoryAdapter,
    checkinQuestionAdapter: CheckinQuestionAdapter,
    checkinPresetAdapter: CheckinPresetAdapter,
    checkinSessionAdapter: CheckinSessionAdapter,
    checkinAnswerAdapter: CheckinAnswerAdapter,
    dayCommentAdapter: DayCommentAdapter,
    dayCaptionAdapter: DayCaptionAdapter,
    noteTagAdapter: NoteTagAdapter,
    noteFolderAdapter: NoteFolderAdapter,
    noteFolderItemAdapter: NoteFolderItemAdapter,
    productivityMetricAdapter: ProductivityMetricAdapter,
    productivityEntryAdapter: ProductivityEntryAdapter,
    homeSectionAdapter: HomeSectionAdapter,
    timerAdapter: TimerAdapter,
    timerRunAdapter: TimerRunAdapter,
    alarmAdapter: AlarmAdapter,
    projectAdapter: ProjectAdapter,
    projectLabelAdapter: ProjectLabelAdapter,
    projectNoteAdapter: ProjectNoteAdapter,
    todoAdapter: TodoAdapter,
    socialContactAdapter: SocialContactAdapter,
    socialLogAdapter: SocialLogAdapter,
) {
    val levels: List<List<SyncTableConfig<Any>>> = listOf(
        // Nivel 0 — sin dependencias.
        listOf(
            SyncTableConfig(
                name = "timers",
                columns = listOf("id", "label", "duration_seconds", "color", "sort_order", "show_in_widget", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = timerAdapter,
            ),
            SyncTableConfig(
                name = "routines",
                columns = listOf("id", "name", "icon", "color", "days_of_week", "sort_order", "active", "pinned_at", "created_at", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = routineAdapter,
            ),
            SyncTableConfig(
                name = "checkin_questions",
                columns = listOf(
                    "id", "question_key", "label", "short_label", "log_format", "scale_type", "scale_steps",
                    "scale_min_label", "scale_max_label", "sort_order", "category_id", "updated_at", "deleted",
                ),
                cursorColumn = "updated_at",
                naturalKeyColumn = "question_key",
                adapter = checkinQuestionAdapter,
            ),
            SyncTableConfig(
                name = "rule_sheets",
                columns = listOf("id", "name", "icon", "sort_order", "pinned_at", "days_of_week", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = ruleSheetAdapter,
            ),
            SyncTableConfig(
                name = "checkin_categories",
                columns = listOf("id", "name", "icon", "sort_order", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = checkinCategoryAdapter,
            ),
            SyncTableConfig(
                name = "note_tags",
                columns = listOf("id", "name", "sort_order", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = noteTagAdapter,
            ),
            SyncTableConfig(
                name = "note_folders",
                columns = listOf("id", "name", "sort_order", "parent_id", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = noteFolderAdapter,
            ),
            SyncTableConfig(
                name = "day_captions",
                columns = listOf("id", "date", "caption", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = dayCaptionAdapter,
            ),
            SyncTableConfig(
                name = "home_sections",
                columns = listOf("id", "sort_order", "updated_at"),
                cursorColumn = "updated_at",
                conflictTarget = "user_id,id",
                adapter = homeSectionAdapter,
            ),
            SyncTableConfig(
                name = "productivity_metrics",
                columns = listOf(
                    "id", "name", "metric_type", "target_value", "comparator", "scale_steps", "scale_min_label",
                    "scale_max_label", "step_labels", "presets", "days_of_week", "sort_order", "updated_at", "deleted",
                ),
                cursorColumn = "updated_at",
                adapter = productivityMetricAdapter,
            ),
            SyncTableConfig(
                name = "projects",
                columns = listOf("id", "name", "icon", "color", "sort_order", "columns", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = projectAdapter,
            ),
            SyncTableConfig(
                name = "social_contacts",
                columns = listOf("id", "name", "symbol", "sort_order", "active", "folder", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = socialContactAdapter,
            ),
        ).map { it.erased() },

        // Nivel 1 — dependen del nivel 0.
        listOf(
            SyncTableConfig(
                name = "note_folder_items",
                columns = listOf("id", "note_id", "folder_id", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = noteFolderItemAdapter,
            ),
            SyncTableConfig(
                name = "routine_tasks",
                columns = listOf("id", "routine_id", "title", "symbol", "timer_id", "sort_order", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = routineTaskAdapter,
            ),
            SyncTableConfig(
                name = "checkin_presets",
                columns = listOf("id", "question_key", "label", "value", "color", "sort_order", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = checkinPresetAdapter,
            ),
            SyncTableConfig(
                name = "checkin_sessions",
                columns = listOf("id", "answered_at", "created_at", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = checkinSessionAdapter,
            ),
            SyncTableConfig(
                name = "day_comments",
                columns = listOf("id", "date", "title", "comment", "sort_order", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = dayCommentAdapter,
            ),
            SyncTableConfig(
                name = "rule_items",
                columns = listOf("id", "sheet_id", "text", "sort_order", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = ruleItemAdapter,
            ),
            SyncTableConfig(
                name = "alarms",
                columns = listOf("id", "label", "time", "days_of_week", "sound", "routine_id", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = alarmAdapter,
            ),
            SyncTableConfig(
                name = "productivity_entries",
                columns = listOf("id", "metric_id", "date", "value", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = productivityEntryAdapter,
            ),
            SyncTableConfig(
                name = "project_labels",
                columns = listOf("id", "project_id", "name", "color", "sort_order", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = projectLabelAdapter,
            ),
            SyncTableConfig(
                name = "project_notes",
                columns = listOf("id", "project_id", "folder", "title", "body", "sort_order", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = projectNoteAdapter,
            ),
            SyncTableConfig(
                name = "todos",
                columns = listOf(
                    "id", "project_id", "column_id", "title", "label_ids", "color", "completed_at", "due_date",
                    "note", "sort_order", "created_at", "updated_at", "deleted",
                ),
                cursorColumn = "updated_at",
                adapter = todoAdapter,
            ),
            SyncTableConfig(
                name = "social_logs",
                columns = listOf("id", "contact_id", "date", "note", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = socialLogAdapter,
            ),
        ).map { it.erased() },

        // Nivel 2 — dependen de routines/timers/checkin_sessions/rule_items.
        listOf(
            SyncTableConfig(
                name = "routine_logs",
                columns = listOf("id", "routine_id", "date", "status", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = routineLogAdapter,
            ),
            SyncTableConfig(
                name = "timer_runs",
                columns = listOf("id", "timer_id", "label", "duration_seconds", "started_at", "ends_at", "status", "remaining_seconds", "updated_at"),
                cursorColumn = "updated_at",
                adapter = timerRunAdapter,
            ),
            SyncTableConfig(
                name = "checkin_answers",
                columns = listOf("id", "session_id", "question_key", "value", "is_preset", "custom_text", "created_at", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = checkinAnswerAdapter,
            ),
            SyncTableConfig(
                name = "rule_item_logs",
                columns = listOf("id", "item_id", "date", "intensity", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = ruleItemLogAdapter,
            ),
        ).map { it.erased() },

        // Nivel 3 — depende de routine_logs + routine_tasks.
        listOf(
            SyncTableConfig(
                name = "routine_task_logs",
                columns = listOf("id", "routine_log_id", "task_id", "checked", "checked_at", "updated_at", "deleted"),
                cursorColumn = "updated_at",
                adapter = routineTaskLogAdapter,
            ),
        ).map { it.erased() },
    )
}
