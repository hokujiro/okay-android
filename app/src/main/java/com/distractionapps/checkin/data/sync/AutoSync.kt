package com.distractionapps.checkin.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.room.InvalidationTracker
import com.distractionapps.checkin.data.db.CheckinDatabase
import com.distractionapps.checkin.data.repository.AuthRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sincronización sin botón. Con la app delante se sincroniza:
 *  - poco después de cada cambio local (agrupando ráfagas, p. ej. escribir una nota),
 *  - cada [POLL_MS] para traer lo que se haya hecho en la web,
 *  - al recuperar la conexión y al iniciar sesión.
 * En segundo plano queda el periódico de WorkManager (SyncScheduler).
 *
 * Una pasada que no trae nada no escribe en las tablas, así que lo que el
 * propio sync escribe no puede encadenar sincronizaciones sin fin.
 */
@Singleton
class AutoSync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: CheckinDatabase,
    private val syncTables: SyncTables,
    private val syncEngine: SyncEngine,
    private val authRepository: AuthRepository,
) {
    private val localChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var foregroundJob: Job? = null

    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        val tables = syncTables.levels.flatten().map { it.name }.toTypedArray()
        database.invalidationTracker.addObserver(
            object : InvalidationTracker.Observer(tables) {
                override fun onInvalidated(tables: Set<String>) {
                    if (!syncEngine.status.value.syncing) localChanges.tryEmit(Unit)
                }
            },
        )
        scope.launch { localChanges.debounce(CHANGE_DEBOUNCE_MS).collect { syncEngine.runSync() } }

        // Al iniciar sesión (Google o email) se sincroniza sin esperar a nada más.
        scope.launch {
            authRepository.session.map { it?.userId }.distinctUntilChanged().drop(1).filterNotNull().collect { syncEngine.runSync() }
        }

        context.getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch { syncEngine.runSync() }
                }
            },
        )
    }

    /** Con la app delante: trae los cambios de la web cada [POLL_MS]. */
    fun onForeground(scope: CoroutineScope) {
        foregroundJob?.cancel()
        foregroundJob = scope.launch {
            while (isActive) {
                syncEngine.runSync()
                delay(POLL_MS)
            }
        }
    }

    fun onBackground() {
        foregroundJob?.cancel()
        foregroundJob = null
        // Lo último que se tocó antes de salir no espera al periódico.
        localChanges.tryEmit(Unit)
    }

    private companion object {
        const val CHANGE_DEBOUNCE_MS = 2_000L
        const val POLL_MS = 30_000L
    }
}
