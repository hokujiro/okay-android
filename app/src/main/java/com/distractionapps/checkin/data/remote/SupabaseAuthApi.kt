package com.distractionapps.checkin.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
    val userId: String,
    val email: String?,
)

class SupabaseAuthException(message: String) : Exception(message)

/** Tiene que estar en Supabase → Authentication → URL Configuration → Redirect URLs. */
const val GOOGLE_REDIRECT = "checkin://auth-callback"

/** Spec (sync/supabaseClient.ts, account/useSession.ts) — llamadas directas al API REST de GoTrue. */
@Singleton
class SupabaseAuthApi @Inject constructor(private val client: OkHttpClient) {
    private val jsonMedia = "application/json".toMediaType()

    private fun request(path: String, body: JSONObject, extraHeaders: Map<String, String> = emptyMap()): JSONObject {
        val builder = Request.Builder()
            .url("${SupabaseConfig.URL}$path")
            .addHeader("apikey", SupabaseConfig.ANON_KEY)
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody(jsonMedia))
        for ((key, value) in extraHeaders) builder.addHeader(key, value)

        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(text) }.getOrDefault(JSONObject())
            if (!response.isSuccessful) {
                val message = json.optString("error_description", json.optString("msg", json.optString("error", "Error de red (${response.code})")))
                throw SupabaseAuthException(message)
            }
            return json
        }
    }

    private fun toSession(json: JSONObject): AuthSession? {
        val accessToken = json.optString("access_token", "")
        if (accessToken.isEmpty()) return null
        val user = json.optJSONObject("user")
        return AuthSession(
            accessToken = accessToken,
            refreshToken = json.optString("refresh_token", ""),
            expiresAtEpochSeconds = (System.currentTimeMillis() / 1000) + json.optLong("expires_in", 3600),
            userId = user?.optString("id").orEmpty(),
            email = user?.optString("email"),
        )
    }

    /** null de vuelta (sin excepción) significa "revisa tu email para confirmar la cuenta". */
    fun signUp(email: String, password: String): AuthSession? {
        val json = request("/auth/v1/signup", JSONObject().put("email", email).put("password", password))
        return toSession(json)
    }

    fun signInWithPassword(email: String, password: String): AuthSession {
        val json = request("/auth/v1/token?grant_type=password", JSONObject().put("email", email).put("password", password))
        return toSession(json) ?: throw SupabaseAuthException("No se pudo iniciar sesión")
    }

    /**
     * Spec (account/googleSignIn.ts): el proveedor Google de Supabase Auth, la misma cuenta
     * entres como entres. Sin code_challenge GoTrue usa el flujo implícito y devuelve la sesión
     * en el fragmento de [GOOGLE_REDIRECT].
     */
    fun googleAuthorizeUrl(): String =
        "${SupabaseConfig.URL}/auth/v1/authorize?provider=google&redirect_to=" + java.net.URLEncoder.encode(GOOGLE_REDIRECT, "UTF-8")

    /** El fragmento de vuelta solo trae tokens: quién es el usuario se pregunta aparte. */
    fun sessionFromTokens(accessToken: String, refreshToken: String, expiresIn: Long): AuthSession {
        val request = Request.Builder()
            .url("${SupabaseConfig.URL}/auth/v1/user")
            .addHeader("apikey", SupabaseConfig.ANON_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val user = runCatching { JSONObject(response.body?.string().orEmpty()) }.getOrDefault(JSONObject())
            if (!response.isSuccessful) throw SupabaseAuthException(user.optString("msg", "No se pudo iniciar sesión con Google"))
            return AuthSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                expiresAtEpochSeconds = (System.currentTimeMillis() / 1000) + expiresIn,
                userId = user.optString("id"),
                email = user.optString("email").takeIf { it.isNotEmpty() },
            )
        }
    }

    fun refresh(refreshToken: String): AuthSession {
        val json = request("/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", refreshToken))
        return toSession(json) ?: throw SupabaseAuthException("Sesión caducada")
    }

    fun invokeFunction(name: String, accessToken: String): JSONObject {
        val builder = Request.Builder()
            .url("${SupabaseConfig.URL}/functions/v1/$name")
            .addHeader("apikey", SupabaseConfig.ANON_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .post(JSONObject().toString().toRequestBody(jsonMedia))
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(text) }.getOrDefault(JSONObject())
            if (!response.isSuccessful) throw SupabaseAuthException(json.optString("error", "Error de red (${response.code})"))
            return json
        }
    }
}
