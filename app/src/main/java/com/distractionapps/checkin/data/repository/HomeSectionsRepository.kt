package com.distractionapps.checkin.data.repository

import com.distractionapps.checkin.data.db.dao.HomeSectionsDao
import com.distractionapps.checkin.data.db.entity.HomeSectionEntity
import com.distractionapps.checkin.data.db.entity.HomeSectionIds
import com.distractionapps.checkin.domain.time.nowIso
import kotlinx.coroutines.flow.Flow
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HomeSectionsRepository @Inject constructor(
    private val dao: HomeSectionsDao,
    @ApplicationContext context: Context,
) {
    // home_sections en Supabase solo guarda el orden: las secciones archivadas se recuerdan en
    // este móvil, no se sincronizan.
    private val prefs = context.getSharedPreferences("home_sections", Context.MODE_PRIVATE)
    private val _archived = MutableStateFlow(prefs.getStringSet(KEY_ARCHIVED, emptySet()).orEmpty().toSet())

    /** Secciones fijas (Check-in, Nota…) quitadas de Inicio. */
    val archived: StateFlow<Set<String>> = _archived.asStateFlow()

    fun setArchived(id: String, archived: Boolean) {
        val next = if (archived) _archived.value + id else _archived.value - id
        prefs.edit().putStringSet(KEY_ARCHIVED, next).apply()
        _archived.value = next
    }

    fun observeSections(): Flow<List<HomeSectionEntity>> = dao.observeSections()

    /** No se crean/borran filas, solo se reordenan — sembrar una vez si la tabla está vacía. */
    suspend fun ensureSeeded() {
        if (dao.count() > 0) return
        val now = nowIso()
        dao.upsertAll(HomeSectionIds.ALL.mapIndexed { index, id -> HomeSectionEntity(id = id, sortOrder = index, updatedAt = now) })
    }

    suspend fun setSortOrder(id: String, sortOrder: Int) {
        dao.upsert(HomeSectionEntity(id = id, sortOrder = sortOrder, updatedAt = nowIso()))
    }

    suspend fun reorder(orderedIds: List<String>) {
        val now = nowIso()
        orderedIds.forEachIndexed { index, id -> dao.upsert(HomeSectionEntity(id = id, sortOrder = index, updatedAt = now)) }
    }

    private companion object {
        const val KEY_ARCHIVED = "archived"
    }
}
