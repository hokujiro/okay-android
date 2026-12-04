package com.distractionapps.checkin.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Una fila fija por HOME_SECTION_IDS. No se crean ni borran, solo se reordenan. */
@Entity(tableName = "home_sections")
data class HomeSectionEntity(
    @PrimaryKey val id: String,
    val sortOrder: Int,
    val updatedAt: String = "",
)

object HomeSectionIds {
    const val CHECKIN = "checkin"
    const val NOTA = "nota"
    const val SOCIAL = "social"
    const val ANALISIS = "analisis"
    const val ALARMAS = "alarmas"

    val ALL = listOf(CHECKIN, NOTA, SOCIAL, ANALISIS, ALARMAS)
}
