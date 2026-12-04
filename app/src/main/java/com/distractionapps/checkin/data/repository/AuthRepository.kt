package com.distractionapps.checkin.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.distractionapps.checkin.data.remote.AuthSession
import com.distractionapps.checkin.data.remote.SupabaseAuthApi
import com.distractionapps.checkin.data.remote.SupabaseAuthException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SignUpResult {
    data class SignedIn(val session: AuthSession) : SignUpResult
    object NeedsEmailConfirmation : SignUpResult
}

/** Spec (account/useSession.ts, sync/supabaseClient.ts) — sesión persistida, equivalente a AsyncStorage + supabase-js. */
@Singleton
class AuthRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val authApi: SupabaseAuthApi,
) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(
            context,
            "checkin_auth",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private val _session = MutableStateFlow(loadStoredSession())
    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    private fun loadStoredSession(): AuthSession? {
        val accessToken = prefs.getString(KEY_ACCESS, null) ?: return null
        return AuthSession(
            accessToken = accessToken,
            refreshToken = prefs.getString(KEY_REFRESH, "").orEmpty(),
            expiresAtEpochSeconds = prefs.getLong(KEY_EXPIRES, 0L),
            userId = prefs.getString(KEY_USER_ID, "").orEmpty(),
            email = prefs.getString(KEY_EMAIL, null),
        )
    }

    private fun persist(session: AuthSession?) {
        _session.value = session
        prefs.edit().apply {
            if (session == null) {
                clear()
            } else {
                putString(KEY_ACCESS, session.accessToken)
                putString(KEY_REFRESH, session.refreshToken)
                putLong(KEY_EXPIRES, session.expiresAtEpochSeconds)
                putString(KEY_USER_ID, session.userId)
                putString(KEY_EMAIL, session.email)
            }
        }.apply()
    }

    suspend fun signUp(email: String, password: String): SignUpResult = withContext(Dispatchers.IO) {
        val result = authApi.signUp(email, password)
        if (result != null) {
            persist(result)
            SignUpResult.SignedIn(result)
        } else {
            SignUpResult.NeedsEmailConfirmation
        }
    }

    suspend fun signIn(email: String, password: String): AuthSession = withContext(Dispatchers.IO) {
        val result = authApi.signInWithPassword(email, password)
        persist(result)
        result
    }

    fun googleAuthorizeUrl(): String = authApi.googleAuthorizeUrl()

    /**
     * Spec (completeGoogleSignInFromUrl): saca la sesión de la URL de vuelta
     * (`#access_token=…&refresh_token=…`). False si no trae ninguna; lanza si trae un error.
     */
    suspend fun completeOAuthRedirect(url: String): Boolean = withContext(Dispatchers.IO) {
        val fragment = url.substringAfter('#', url.substringAfter('?', ""))
        val params = fragment.split('&').mapNotNull { pair ->
            val key = pair.substringBefore('=', "").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            key to java.net.URLDecoder.decode(pair.substringAfter('='), "UTF-8")
        }.toMap()
        (params["error_description"] ?: params["error"])?.let { throw SupabaseAuthException(it) }
        val access = params["access_token"] ?: return@withContext false
        val refresh = params["refresh_token"] ?: return@withContext false
        persist(authApi.sessionFromTokens(access, refresh, params["expires_in"]?.toLongOrNull() ?: 3600))
        true
    }

    /** Sólo local — el server no necesita "cerrar" nada que no sea una sesión por token. */
    fun signOutLocal() = persist(null)

    /** Token vigente, refrescando si hace falta; null si no hay sesión o el refresh falla. */
    suspend fun validAccessToken(): String? = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext null
        val nowPlusMargin = (System.currentTimeMillis() / 1000) + 60
        if (current.expiresAtEpochSeconds > nowPlusMargin) return@withContext current.accessToken
        val refreshed = runCatching { authApi.refresh(current.refreshToken) }.getOrNull() ?: return@withContext null
        persist(refreshed)
        refreshed.accessToken
    }

    suspend fun deleteAccount() = withContext(Dispatchers.IO) {
        val token = validAccessToken() ?: throw IllegalStateException("No hay sesión")
        authApi.invokeFunction("delete-account", token)
        signOutLocal()
    }

    companion object {
        private const val KEY_ACCESS = "access_token"
        private const val KEY_REFRESH = "refresh_token"
        private const val KEY_EXPIRES = "expires_at"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_EMAIL = "email"
    }
}
