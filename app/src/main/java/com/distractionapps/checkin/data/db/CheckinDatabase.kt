package com.distractionapps.checkin.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.migration.Migration
import com.distractionapps.checkin.data.db.dao.AlarmsDao
import com.distractionapps.checkin.data.db.dao.CheckinsDao
import com.distractionapps.checkin.data.db.dao.HomeSectionsDao
import com.distractionapps.checkin.data.db.dao.NotesDao
import com.distractionapps.checkin.data.db.dao.ProductivityDao
import com.distractionapps.checkin.data.db.dao.ProjectsDao
import com.distractionapps.checkin.data.db.dao.RoutinesDao
import com.distractionapps.checkin.data.db.dao.RulesDao
import com.distractionapps.checkin.data.db.dao.SocialDao
import com.distractionapps.checkin.data.db.dao.SyncStateDao
import com.distractionapps.checkin.data.db.dao.TimersDao
import com.distractionapps.checkin.data.db.entity.AlarmEntity
import com.distractionapps.checkin.data.db.entity.CheckinAnswerEntity
import com.distractionapps.checkin.data.db.entity.CheckinCategoryEntity
import com.distractionapps.checkin.data.db.entity.CheckinPresetEntity
import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity
import com.distractionapps.checkin.data.db.entity.CheckinSessionEntity
import com.distractionapps.checkin.data.db.entity.DayCaptionEntity
import com.distractionapps.checkin.data.db.entity.DayCommentEntity
import com.distractionapps.checkin.data.db.entity.HomeSectionEntity
import com.distractionapps.checkin.data.db.entity.NoteTagEntity
import com.distractionapps.checkin.data.db.entity.NoteFolderEntity
import com.distractionapps.checkin.data.db.entity.NoteFolderItemEntity
import com.distractionapps.checkin.data.db.entity.ProductivityEntryEntity
import com.distractionapps.checkin.data.db.entity.ProductivityMetricEntity
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.ProjectLabelEntity
import com.distractionapps.checkin.data.db.entity.ProjectNoteEntity
import com.distractionapps.checkin.data.db.entity.RoutineEntity
import com.distractionapps.checkin.data.db.entity.RoutineLogEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskLogEntity
import com.distractionapps.checkin.data.db.entity.RuleItemEntity
import com.distractionapps.checkin.data.db.entity.RuleItemLogEntity
import com.distractionapps.checkin.data.db.entity.RuleSheetEntity
import com.distractionapps.checkin.data.db.entity.SocialContactEntity
import com.distractionapps.checkin.data.db.entity.SocialLogEntity
import com.distractionapps.checkin.data.db.entity.SyncStateEntity
import com.distractionapps.checkin.data.db.entity.TimerEntity
import com.distractionapps.checkin.data.db.entity.TimerRunEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity

// Fase 1: rutinas/reglas/check-ins/notas/productividad/home_sections.
// Fase 2 (v2): timers/timer_runs/alarms. Fase 3 (v3): sync_state. El resto
// del esquema (projects, social...) se añade en fases posteriores vía
// migraciones Room reales — nunca destructivo una vez haya datos.
@Database(
    entities = [
        RoutineEntity::class, RoutineTaskEntity::class, RoutineLogEntity::class, RoutineTaskLogEntity::class,
        RuleSheetEntity::class, RuleItemEntity::class, RuleItemLogEntity::class,
        CheckinCategoryEntity::class, CheckinQuestionEntity::class, CheckinPresetEntity::class,
        CheckinSessionEntity::class, CheckinAnswerEntity::class,
        DayCommentEntity::class, DayCaptionEntity::class, NoteTagEntity::class,
        NoteFolderEntity::class, NoteFolderItemEntity::class,
        ProductivityMetricEntity::class, ProductivityEntryEntity::class,
        HomeSectionEntity::class,
        TimerEntity::class, TimerRunEntity::class, AlarmEntity::class,
        SyncStateEntity::class,
        ProjectEntity::class, ProjectNoteEntity::class, ProjectLabelEntity::class, TodoEntity::class,
        SocialContactEntity::class, SocialLogEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class CheckinDatabase : RoomDatabase() {
    abstract fun routinesDao(): RoutinesDao
    abstract fun rulesDao(): RulesDao
    abstract fun checkinsDao(): CheckinsDao
    abstract fun notesDao(): NotesDao
    abstract fun productivityDao(): ProductivityDao
    abstract fun homeSectionsDao(): HomeSectionsDao
    abstract fun timersDao(): TimersDao
    abstract fun alarmsDao(): AlarmsDao
    abstract fun syncStateDao(): SyncStateDao
    abstract fun projectsDao(): ProjectsDao
    abstract fun socialDao(): SocialDao

    companion object {
        const val DATABASE_NAME = "checkin.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `timers` (" +
                        "`id` TEXT NOT NULL, `label` TEXT NOT NULL, `durationSeconds` INTEGER NOT NULL, " +
                        "`color` TEXT, `sortOrder` INTEGER NOT NULL, `showInWidget` INTEGER NOT NULL, " +
                        "`updatedAt` TEXT NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `timer_runs` (" +
                        "`id` TEXT NOT NULL, `timerId` TEXT, `label` TEXT NOT NULL, `durationSeconds` INTEGER NOT NULL, " +
                        "`startedAt` TEXT NOT NULL, `endsAt` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                        "`remainingSeconds` INTEGER, `notificationId` INTEGER, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_timer_runs_status` ON `timer_runs` (`status`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `alarms` (" +
                        "`id` TEXT NOT NULL, `label` TEXT NOT NULL, `time` TEXT NOT NULL, `daysOfWeek` TEXT NOT NULL, " +
                        "`enabled` INTEGER NOT NULL, `sound` TEXT, `routineId` TEXT, `updatedAt` TEXT NOT NULL, " +
                        "`deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarms_routineId` ON `alarms` (`routineId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sync_state` (" +
                        "`tableName` TEXT NOT NULL, `lastPushedAt` TEXT NOT NULL, `lastPulledAt` TEXT NOT NULL, " +
                        "PRIMARY KEY(`tableName`))",
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `projects` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `icon` TEXT NOT NULL, `color` TEXT, " +
                        "`sortOrder` INTEGER NOT NULL, `columns` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, " +
                        "`deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `project_notes` (" +
                        "`id` TEXT NOT NULL, `projectId` TEXT, `folder` TEXT, `title` TEXT NOT NULL, " +
                        "`body` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, " +
                        "`deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_notes_projectId` ON `project_notes` (`projectId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `project_labels` (" +
                        "`id` TEXT NOT NULL, `projectId` TEXT NOT NULL, `name` TEXT NOT NULL, `color` TEXT NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, `deleted` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_labels_projectId` ON `project_labels` (`projectId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `todos` (" +
                        "`id` TEXT NOT NULL, `projectId` TEXT, `columnId` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`labelIds` TEXT, `color` TEXT, `completedAt` TEXT, `dueDate` TEXT, `note` TEXT, " +
                        "`sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, `deleted` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_todos_projectId` ON `todos` (`projectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_todos_columnId` ON `todos` (`columnId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `social_contacts` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `symbol` TEXT NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL, `active` INTEGER NOT NULL, `folder` TEXT, " +
                        "`updatedAt` TEXT NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `social_logs` (" +
                        "`id` TEXT NOT NULL, `contactId` TEXT NOT NULL, `date` TEXT NOT NULL, `note` TEXT, " +
                        "`updatedAt` TEXT NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_social_logs_date` ON `social_logs` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_social_logs_contactId` ON `social_logs` (`contactId`)")
            }
        }

        // Fecha de creación de las tareas. Las que ya existían toman su updatedAt, igual que en Supabase.
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `todos` ADD COLUMN `createdAt` TEXT")
                db.execSQL("UPDATE `todos` SET `createdAt` = `updatedAt` WHERE `createdAt` IS NULL")
            }
        }

        // Carpetas de notas (ya existían en Supabase y en la web).
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `note_folders` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, " +
                        "`parentId` TEXT, `updatedAt` TEXT NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `note_folder_items` (`id` TEXT NOT NULL, `noteId` TEXT NOT NULL, `folderId` TEXT NOT NULL, " +
                        "`updatedAt` TEXT NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_folder_items_folderId` ON `note_folder_items` (`folderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_folder_items_noteId` ON `note_folder_items` (`noteId`)")
            }
        }
    }
}
