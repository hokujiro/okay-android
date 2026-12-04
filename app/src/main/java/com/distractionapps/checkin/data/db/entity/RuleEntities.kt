package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "rule_sheets")
data class RuleSheetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "",
    val sortOrder: Int = 0,
    val pinnedAt: String? = null,
    val daysOfWeek: String? = null,
    val updatedAt: String,
    val deleted: Boolean = false,
)

@Entity(tableName = "rule_items", indices = [Index("sheetId")])
data class RuleItemEntity(
    @PrimaryKey val id: String,
    val sheetId: String,
    val text: String,
    val sortOrder: Int = 0,
    val updatedAt: String,
    val deleted: Boolean = false,
)

@Entity(tableName = "rule_item_logs", indices = [Index("date"), Index("itemId")])
data class RuleItemLogEntity(
    @PrimaryKey val id: String,
    val itemId: String,
    val date: String,
    val intensity: Int = 1,
    val updatedAt: String = "",
    val deleted: Boolean = false,
)
