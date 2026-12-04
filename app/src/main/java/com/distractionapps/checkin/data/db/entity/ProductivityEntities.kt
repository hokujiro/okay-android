package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Misma forma que una pregunta de check-in (scale/labels/numeric) + criterio "productivo". */
@Entity(tableName = "productivity_metrics")
data class ProductivityMetricEntity(
    @PrimaryKey val id: String,
    val name: String,
    val metricType: String,
    val targetValue: String? = null,
    val comparator: String? = null,
    val scaleSteps: Int? = null,
    val scaleMinLabel: String? = null,
    val scaleMaxLabel: String? = null,
    val stepLabels: String? = null,
    val presets: String? = null,
    val daysOfWeek: String? = null,
    val sortOrder: Int = 0,
    val updatedAt: String,
    val deleted: Boolean = false,
)

/** Único por (metric, date) — reentrar un día actualiza en vez de duplicar. */
@Entity(tableName = "productivity_entries", indices = [Index("date"), Index("metricId")])
data class ProductivityEntryEntity(
    @PrimaryKey val id: String,
    val metricId: String,
    val date: String,
    val value: String,
    val updatedAt: String,
    val deleted: Boolean = false,
)
