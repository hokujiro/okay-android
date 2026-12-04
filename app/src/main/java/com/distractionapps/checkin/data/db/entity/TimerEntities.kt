package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey val id: String,
    val label: String,
    val durationSeconds: Int,
    val color: String? = null,
    val sortOrder: Int = 0,
    val showInWidget: Boolean = false,
    val updatedAt: String,
    val deleted: Boolean = false,
)

object TimerRunStatus {
    const val RUNNING = "running"
    const val PAUSED = "paused"
    const val COMPLETED = "completed"
    const val CANCELLED = "cancelled"
}

@Entity(tableName = "timer_runs", indices = [Index("status")])
data class TimerRunEntity(
    @PrimaryKey val id: String,
    val timerId: String?,
    val label: String,
    val durationSeconds: Int,
    val startedAt: String,
    val endsAt: String,
    val status: String = TimerRunStatus.RUNNING,
    val remainingSeconds: Int? = null,
    /** Request code usado al agendar la notificación de "tiempo terminado" (sólo local, nunca sync). */
    val notificationId: Int? = null,
    val updatedAt: String = "",
)
