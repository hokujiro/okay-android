package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "checkin_categories")
data class CheckinCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "",
    val sortOrder: Int = 0,
    val updatedAt: String,
    val deleted: Boolean = false,
)

/** scaleType: "scale" | "labels" | "numeric". logFormat: "label_value" | "value_only". */
@Entity(tableName = "checkin_questions", indices = [Index("questionKey", unique = true)])
data class CheckinQuestionEntity(
    @PrimaryKey val id: String,
    val questionKey: String,
    val label: String,
    val shortLabel: String? = null,
    val logFormat: String = "label_value",
    val scaleType: String,
    val scaleSteps: Int? = null,
    val scaleMinLabel: String? = null,
    val scaleMaxLabel: String? = null,
    val sortOrder: Int = 0,
    val categoryId: String? = null,
    val updatedAt: String,
    val deleted: Boolean = false,
)

/** Para scale: value = número de paso como string. Sin FK real (join por value). */
@Entity(tableName = "checkin_presets", indices = [Index("questionKey")])
data class CheckinPresetEntity(
    @PrimaryKey val id: String,
    val questionKey: String,
    val label: String,
    val value: String,
    val color: String? = null,
    val sortOrder: Int = 0,
    val updatedAt: String = "",
    val deleted: Boolean = false,
)

@Entity(tableName = "checkin_sessions", indices = [Index("answeredAt")])
data class CheckinSessionEntity(
    @PrimaryKey val id: String,
    val answeredAt: String,
    val createdAt: String,
    val updatedAt: String,
    val deleted: Boolean = false,
)

@Entity(tableName = "checkin_answers", indices = [Index("sessionId"), Index("questionKey")])
data class CheckinAnswerEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val questionKey: String,
    val value: String,
    val isPreset: Boolean = true,
    val customText: String? = null,
    val photoUri: String? = null,
    val createdAt: String = "",
    val updatedAt: String,
    val deleted: Boolean = false,
)
