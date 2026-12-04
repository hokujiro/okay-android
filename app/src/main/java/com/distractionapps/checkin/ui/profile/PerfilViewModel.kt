package com.distractionapps.checkin.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.dao.SyncStateDao
import com.distractionapps.checkin.data.remote.AuthSession
import com.distractionapps.checkin.data.remote.SupabaseAuthException
import com.distractionapps.checkin.data.repository.AuthRepository
import com.distractionapps.checkin.data.repository.DataWipeRepository
import com.distractionapps.checkin.data.repository.SignUpResult
import com.distractionapps.checkin.data.sync.SyncEngine
import com.distractionapps.checkin.data.sync.SyncStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PerfilFormState(
    val mode: String = "login",
    val email: String = "",
    val password: String = "",
    val busy: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

data class PerfilUiState(
    val session: AuthSession? = null,
    val syncStatus: SyncStatus = SyncStatus(),
    val lastSync: String = "",
    val form: PerfilFormState = PerfilFormState(),
    val deletingAccount: Boolean = false,
)

@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val syncEngine: SyncEngine,
    private val dataWipeRepository: DataWipeRepository,
    private val syncStateDao: SyncStateDao,
) : ViewModel() {

    private val _form = MutableStateFlow(PerfilFormState())
    private val _deleting = MutableStateFlow(false)
    private val lastSync = syncStateDao.observeAll().map { rows ->
        rows.fold("") { max, row ->
            val latest = if (row.lastPulledAt > row.lastPushedAt) row.lastPulledAt else row.lastPushedAt
            if (latest > max) latest else max
        }
    }

    val uiState: StateFlow<PerfilUiState> = combine(
        authRepository.session, syncEngine.status, lastSync, _form,
    ) { session, syncStatus, last, form ->
        PerfilUiState(session = session, syncStatus = syncStatus, lastSync = last, form = form)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PerfilUiState())

    fun setMode(mode: String) = updateForm { it.copy(mode = mode, errorMessage = null, infoMessage = null) }
    fun setEmail(value: String) = updateForm { it.copy(email = value) }
    fun setPassword(value: String) = updateForm { it.copy(password = value) }
    fun clearMessages() = updateForm { it.copy(errorMessage = null, infoMessage = null) }

    private fun updateForm(transform: (PerfilFormState) -> PerfilFormState) {
        _form.value = transform(_form.value)
    }

    fun submit() {
        val state = _form.value
        if (state.email.isBlank() || state.password.isBlank() || state.busy) return
        if (state.mode == "signup" && !passwordIsStrong(state.password)) {
            updateForm { it.copy(errorMessage = PASSWORD_RULE, infoMessage = null) }
            return
        }
        viewModelScope.launch {
            updateForm { it.copy(busy = true, errorMessage = null, infoMessage = null) }
            try {
                if (state.mode == "signup") {
                    when (authRepository.signUp(state.email.trim(), state.password)) {
                        is SignUpResult.SignedIn -> onSignedIn()
                        SignUpResult.NeedsEmailConfirmation ->
                            updateForm { it.copy(busy = false, password = "", infoMessage = "Te hemos enviado un enlace para confirmar la cuenta.") }
                    }
                } else {
                    authRepository.signIn(state.email.trim(), state.password)
                    onSignedIn()
                }
            } catch (error: SupabaseAuthException) {
                updateForm { it.copy(busy = false, errorMessage = error.message) }
            } catch (error: Exception) {
                updateForm { it.copy(busy = false, errorMessage = error.message ?: "Error de red") }
            }
        }
    }

    private suspend fun onSignedIn() {
        updateForm { PerfilFormState() }
        syncEngine.runSync()
    }

    /** Abre Google en el navegador; la vuelta la recoge MainActivity (checkin://auth-callback). */
    fun signInWithGoogle(context: android.content.Context) {
        updateForm { it.copy(errorMessage = null, infoMessage = null) }
        runCatching {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(authRepository.googleAuthorizeUrl())),
            )
        }.onFailure { updateForm { s -> s.copy(errorMessage = "No hay navegador para abrir Google") } }
    }

    fun signOut() {
        authRepository.signOutLocal()
        updateForm { PerfilFormState() }
    }


    fun deleteAccount(onDone: () -> Unit) {
        viewModelScope.launch {
            _deleting.value = true
            try {
                authRepository.deleteAccount()
                dataWipeRepository.wipeLocalData()
                onDone()
            } catch (error: Exception) {
                updateForm { it.copy(errorMessage = error.message ?: "No se pudo eliminar la cuenta") }
            } finally {
                _deleting.value = false
            }
        }
    }
}

/**
 * La misma regla que exige Supabase Auth en este proyecto (longitud mínima y caracteres
 * obligatorios, puesta en el panel): se mira antes aquí para decirla clara en vez de
 * enseñar el mensaje en crudo del servidor. Igual que account/passwordRules.ts en web.
 */
internal const val PASSWORD_RULE = "Mínimo 8 caracteres, con una mayúscula, una minúscula y un número."

internal fun passwordIsStrong(password: String): Boolean =
    password.length >= 8 && password.any { it in 'a'..'z' } && password.any { it in 'A'..'Z' } && password.any { it in '0'..'9' }
