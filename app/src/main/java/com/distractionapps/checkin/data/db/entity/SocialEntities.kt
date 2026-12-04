package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Spec §1/§9 (schema.ts: social_contacts). folder = nombre, no FK. */
@Entity(tableName = "social_contacts")
data class SocialContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val symbol: String = "",
    val sortOrder: Int = 0,
    val active: Boolean = true,
    val folder: String? = null,
    val updatedAt: String,
    val deleted: Boolean = false,
)

/** Una fila por contacto por día que lo viste (presencia). */
@Entity(tableName = "social_logs", indices = [Index("date"), Index("contactId")])
data class SocialLogEntity(
    @PrimaryKey val id: String,
    val contactId: String,
    val date: String,
    val note: String? = null,
    val updatedAt: String,
    val deleted: Boolean = false,
)
