package com.distractionapps.checkin.data.sync

import com.distractionapps.checkin.data.db.dao.SyncStateDao
import com.distractionapps.checkin.data.db.entity.SyncStateEntity
import com.distractionapps.checkin.data.remote.SupabaseRestApi
import com.distractionapps.checkin.data.repository.AuthRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton

private const val EPOCH = "1970-01-01T00:00:00Z"

data class SyncStatus(val syncing: Boolean = false, val initial: Boolean = false)

/** Spec (sync/engine.ts, push.ts, pull.ts, status.ts): orquesta push+pull por nivel, con estado observable. */
@Singleton
class SyncEngine @Inject constructor(
    private val authRepository: AuthRepository,
    private val restApi: SupabaseRestApi,
    private val syncStateDao: SyncStateDao,
    private val reconcile: SyncReconcile,
    private val syncTables: SyncTables,
) {
    private val _status = MutableStateFlow(SyncStatus())
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private var inFlight: kotlinx.coroutines.Deferred<Unit>? = null

    private suspend fun pushTable(config: SyncTableConfig<Any>) {
        val token = authRepository.validAccessToken() ?: return
        val cursors = syncStateDao.get(config.name)
        val lastPushedAt = cursors?.lastPushedAt.orEmpty()

        val rows = config.adapter.getLocalChangedSince(lastPushedAt)
        if (rows.isEmpty()) return

        val payload = JSONArray()
        var maxCursor = lastPushedAt
        for (row in rows) {
            payload.put(config.adapter.toRemoteJson(row))
            val cursor = config.adapter.localCursor(row)
            if (cursor > maxCursor) maxCursor = cursor
        }
        restApi.upsert(token, config.name, payload, config.conflictTarget)
        syncStateDao.upsert(SyncStateEntity(config.name, lastPushedAt = maxCursor, lastPulledAt = cursors?.lastPulledAt.orEmpty()))
    }

    private suspend fun pullTable(config: SyncTableConfig<Any>): List<String> {
        val token = authRepository.validAccessToken() ?: return emptyList()
        val cursors = syncStateDao.get(config.name)
        val lastPulledAt = cursors?.lastPulledAt.orEmpty().ifEmpty { EPOCH }

        val remoteRows = restApi.selectChangedSince(token, config.name, config.columns, lastPulledAt)
        if (remoteRows.length() == 0) return emptyList()

        val rowsJson = (0 until remoteRows.length()).map { remoteRows.getJSONObject(it) }
        val ids = rowsJson.map { it.getString("id") }
        val localById = config.adapter.findLocalByIds(ids).toMutableMap()

        val naturalKeyColumn = config.naturalKeyColumn
        val localByNaturalKey = if (naturalKeyColumn != null) {
            config.adapter.findLocalByNaturalKeys(rowsJson.mapNotNull { it.optString(naturalKeyColumn).takeIf { k -> k.isNotEmpty() } })
        } else {
            emptyMap()
        }

        val appliedIds = mutableListOf<String>()
        var maxSyncedAt = lastPulledAt
        for (remote in rowsJson) {
            val id = remote.getString("id")
            var existing = localById[id]

            // Misma fila nacida dos veces (una por dispositivo) bajo la misma naturalKey:
            // el id remoto gana siempre, para que todos los dispositivos converjan — spec pull.ts.
            if (existing == null && naturalKeyColumn != null) {
                val key = remote.optString(naturalKeyColumn)
                val twin = localByNaturalKey[key]
                if (twin != null) {
                    config.adapter.renameLocalId(config.adapter.localId(twin), id)
                    existing = twin
                    localById[id] = twin
                }
            }

            // Última escritura gana por cursor de DOMINIO (updatedAt/createdAt): un empate o un
            // local más nuevo se ignora (ya está en cola para push) — spec pull.ts.
            val remoteDomainCursor = remote.optString(config.cursorColumn)
            if (existing == null || remoteDomainCursor > config.adapter.localCursor(existing)) {
                config.adapter.applyRemote(id, remote, existing)
                appliedIds.add(id)
            }

            val syncedAt = remote.optString("_synced_at")
            if (syncedAt > maxSyncedAt) maxSyncedAt = syncedAt
        }

        syncStateDao.upsert(SyncStateEntity(config.name, lastPushedAt = cursors?.lastPushedAt.orEmpty(), lastPulledAt = maxSyncedAt))
        return appliedIds
    }

    private suspend fun syncTable(config: SyncTableConfig<Any>) {
        try {
            pushTable(config)
        } catch (error: Exception) {
            android.util.Log.w("SyncEngine", "${config.name} push failed, skipping", error)
        }
        try {
            val appliedIds = pullTable(config)
            if (appliedIds.isNotEmpty()) reconcile.afterPull(config.name, appliedIds)
        } catch (error: Exception) {
            android.util.Log.w("SyncEngine", "${config.name} pull failed, skipping", error)
        }
    }

    private suspend fun doSync() {
        if (authRepository.session.value == null) return
        val everPulled = syncStateDao.countEverPulled() > 0
        _status.value = SyncStatus(syncing = true, initial = !everPulled)
        try {
            coroutineScope {
                for (level in syncTables.levels) {
                    level.map { config -> launch { syncTable(config) } }.forEach { it.join() }
                }
            }
        } finally {
            _status.value = SyncStatus(syncing = false, initial = false)
        }
    }

    /** Coalesce: llamadas concurrentes (foreground + periódico + botón manual) colapsan en una pasada. */
    suspend fun runSync() {
        val current = inFlight
        if (current != null && current.isActive) {
            current.await()
            return
        }
        coroutineScope {
            val job = async { doSync() }
            inFlight = job
            try {
                job.await()
            } finally {
                if (inFlight === job) inFlight = null
            }
        }
    }
}
