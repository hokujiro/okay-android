package com.distractionapps.checkin.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

class SupabaseRestException(message: String) : Exception(message)

/** Spec (sync/push.ts, sync/pull.ts) — llamadas PostgREST directas (select/upsert). */
@Singleton
class SupabaseRestApi @Inject constructor(private val client: OkHttpClient) {
    private val jsonMedia = "application/json".toMediaType()

    /**
     * Filas remotas cuyo cursor de servidor `_synced_at` es estrictamente mayor que `since`,
     * ordenadas ascendente — spec (pull.ts): el filtro de pull SIEMPRE es `_synced_at`
     * (cursor de servidor), nunca el `updatedAt` de dominio (ese sólo decide el push).
     */
    fun selectChangedSince(accessToken: String, table: String, columns: List<String>, since: String): JSONArray {
        val select = (columns + "_synced_at").distinct().joinToString(",")
        val url = "${SupabaseConfig.URL}/rest/v1/$table?select=$select&_synced_at=gt.${encode(since)}&order=_synced_at.asc"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", SupabaseConfig.ANON_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        return execute(request)
    }

    fun upsert(accessToken: String, table: String, rows: JSONArray, conflictTarget: String) {
        if (rows.length() == 0) return
        val url = "${SupabaseConfig.URL}/rest/v1/$table?on_conflict=$conflictTarget"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", SupabaseConfig.ANON_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(rows.toString().toRequestBody(jsonMedia))
            .build()
        execute(request)
    }

    private fun execute(request: Request): JSONArray {
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(text).optString("message", text) }.getOrDefault(text)
                throw SupabaseRestException("${request.method} ${request.url.encodedPath} (${response.code}): $detail")
            }
            if (text.isBlank()) return JSONArray()
            return runCatching { JSONArray(text) }.getOrDefault(JSONArray())
        }
    }

    private fun encode(value: String): String = java.net.URLEncoder.encode(value, "UTF-8")
}
