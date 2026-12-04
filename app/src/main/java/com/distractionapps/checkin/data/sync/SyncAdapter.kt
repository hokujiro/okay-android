package com.distractionapps.checkin.data.sync

import org.json.JSONObject

/**
 * Spec (sync/tables.ts): el puente entre una tabla Room y su espejo en
 * Supabase. En el original esto era genérico porque JS no tiene tipos
 * estáticos — aquí cada tabla implementa esta interfaz con un puñado de
 * líneas directas en vez de reflexión, que es el equivalente idiomático en
 * Kotlin sin perder la misma arquitectura (motor genérico + un adapter por
 * tabla).
 */
interface SyncAdapter<T : Any> {
    /** Filas locales con `cursorColumn` (updatedAt/createdAt) > cursor, para empujar. */
    suspend fun getLocalChangedSince(cursor: String): List<T>

    fun localId(row: T): String

    /** Valor de `cursorColumn` de esta fila — decide el máximo nuevo cursor de push. */
    fun localCursor(row: T): String

    /** Sólo la tabla con `naturalKey` (checkin_questions) lo sobreescribe. */
    fun localNaturalKey(row: T): String? = null

    /** JSON remoto (snake_case) con exactamente las columnas sincronizadas, incluido `id`. */
    fun toRemoteJson(row: T): JSONObject

    suspend fun findLocalByIds(ids: List<String>): Map<String, T>

    suspend fun findLocalByNaturalKeys(keys: List<String>): Map<String, T> = emptyMap()

    /** Sólo se llama cuando `naturalKeyColumn` está configurado: funde el id local en el remoto. */
    suspend fun renameLocalId(oldId: String, newId: String) {}

    /**
     * Escribe la fila remota localmente. `existing` es la fila local ya presente con ese id (tras
     * un posible renameLocalId), o null si es nueva en este dispositivo — un update debe
     * preservar las columnas NO sincronizadas de `existing` (p.ej. `checkin_answers.photoUri`);
     * un insert aplica en su lugar los valores por defecto de esas columnas (p.ej.
     * `alarms.enabled=false`).
     */
    suspend fun applyRemote(id: String, remote: JSONObject, existing: T?)
}

data class SyncTableConfig<T : Any>(
    val name: String,
    /** Nombres de columna remotos (snake_case), SIEMPRE incluye "id". */
    val columns: List<String>,
    /** Columna local (snake_case) usada como cursor de push: "updated_at" o "created_at". */
    val cursorColumn: String,
    val conflictTarget: String = "id",
    val naturalKeyColumn: String? = null,
    val adapter: SyncAdapter<T>,
)

/** Para que SYNC_LEVELS pueda mezclar configs de distintos `T` en una sola lista. */
@Suppress("UNCHECKED_CAST")
fun <T : Any> SyncTableConfig<T>.erased(): SyncTableConfig<Any> = this as SyncTableConfig<Any>
