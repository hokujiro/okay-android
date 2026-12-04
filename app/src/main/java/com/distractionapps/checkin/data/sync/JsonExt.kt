package com.distractionapps.checkin.data.sync

import org.json.JSONObject

fun JSONObject.optStringOrNull(key: String): String? = if (!has(key) || isNull(key)) null else getString(key)

fun JSONObject.optIntOrNull(key: String): Int? = if (!has(key) || isNull(key)) null else getInt(key)

fun JSONObject.optBooleanStrict(key: String, default: Boolean): Boolean = if (!has(key) || isNull(key)) default else getBoolean(key)

fun JSONObject.putOrNull(key: String, value: String?): JSONObject = put(key, value ?: JSONObject.NULL)

fun JSONObject.putOrNull(key: String, value: Int?): JSONObject = put(key, value ?: JSONObject.NULL)
