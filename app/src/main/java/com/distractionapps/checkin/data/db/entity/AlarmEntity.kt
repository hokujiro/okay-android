package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "alarms", indices = [Index("routineId")])
data class AlarmEntity(
    @PrimaryKey val id: String,
    val label: String,
    /** "HH:mm" */
    val time: String,
    /** JSON array de días 0-6 (0=domingo, como Date#getDay()). */
    val daysOfWeek: String,
    val enabled: Boolean = true,
    val sound: String? = null,
    val routineId: String? = null,
    val updatedAt: String,
    val deleted: Boolean = false,
)
