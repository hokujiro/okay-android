package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Spec (sync/syncState.ts): un cursor por tabla sincronizada. Nunca viaja a Supabase. */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val tableName: String,
    val lastPushedAt: String = "",
    val lastPulledAt: String = "",
)
