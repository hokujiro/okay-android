package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Spec §1. `autoFloat` es desktop-only, omitido a propósito.
@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "",
    val color: String? = null,
    val daysOfWeek: String? = null,
    val sortOrder: Int = 0,
    val active: Boolean = true,
    val pinnedAt: String? = null,
    val createdAt: String,
    val updatedAt: String,
    val deleted: Boolean = false,
)

@Entity(tableName = "routine_tasks", indices = [Index("routineId")])
data class RoutineTaskEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val title: String,
    val symbol: String = "",
    val timerId: String? = null,
    val sortOrder: Int = 0,
    val updatedAt: String,
    val deleted: Boolean = false,
)

@Entity(tableName = "routine_logs", indices = [Index("date"), Index("routineId")])
data class RoutineLogEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val date: String,
    val status: String,
    val updatedAt: String,
    val deleted: Boolean = false,
)

@Entity(tableName = "routine_task_logs", indices = [Index("routineLogId")])
data class RoutineTaskLogEntity(
    @PrimaryKey val id: String,
    val routineLogId: String,
    val taskId: String,
    val checked: Boolean = false,
    val checkedAt: String? = null,
    val updatedAt: String = "",
    val deleted: Boolean = false,
)
