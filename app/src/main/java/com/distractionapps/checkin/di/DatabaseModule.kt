package com.distractionapps.checkin.di

import android.content.Context
import androidx.room.Room
import com.distractionapps.checkin.data.db.CheckinDatabase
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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CheckinDatabase =
        Room.databaseBuilder(context, CheckinDatabase::class.java, CheckinDatabase.DATABASE_NAME)
            .addMigrations(CheckinDatabase.MIGRATION_1_2, CheckinDatabase.MIGRATION_2_3, CheckinDatabase.MIGRATION_3_4, CheckinDatabase.MIGRATION_4_5, CheckinDatabase.MIGRATION_5_6)
            .build()

    @Provides
    fun provideRoutinesDao(db: CheckinDatabase): RoutinesDao = db.routinesDao()

    @Provides
    fun provideRulesDao(db: CheckinDatabase): RulesDao = db.rulesDao()

    @Provides
    fun provideCheckinsDao(db: CheckinDatabase): CheckinsDao = db.checkinsDao()

    @Provides
    fun provideNotesDao(db: CheckinDatabase): NotesDao = db.notesDao()

    @Provides
    fun provideProductivityDao(db: CheckinDatabase): ProductivityDao = db.productivityDao()

    @Provides
    fun provideHomeSectionsDao(db: CheckinDatabase): HomeSectionsDao = db.homeSectionsDao()

    @Provides
    fun provideTimersDao(db: CheckinDatabase): TimersDao = db.timersDao()

    @Provides
    fun provideAlarmsDao(db: CheckinDatabase): AlarmsDao = db.alarmsDao()

    @Provides
    fun provideSyncStateDao(db: CheckinDatabase): SyncStateDao = db.syncStateDao()

    @Provides
    fun provideProjectsDao(db: CheckinDatabase): ProjectsDao = db.projectsDao()

    @Provides
    fun provideSocialDao(db: CheckinDatabase): SocialDao = db.socialDao()
}
