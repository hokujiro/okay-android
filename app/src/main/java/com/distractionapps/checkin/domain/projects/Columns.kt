package com.distractionapps.checkin.domain.projects

import org.json.JSONArray
import org.json.JSONObject

/** Puerto directo de `features/projects/columns.ts` — vocabulario del tablero, sin storage. */

data class ProjectColumn(val id: String, val name: String)

val DEFAULT_COLUMNS = listOf(
    ProjectColumn("todo", "To-do"),
    ProjectColumn("doing", "In progress"),
    ProjectColumn("done", "Done"),
)

/** Columna implícita que nunca se guarda en `projects.columns`. */
val BACKLOG_COLUMN = ProjectColumn("backlog", "Backlog")

fun parseColumns(raw: String): List<ProjectColumn> = runCatching {
    val array = JSONArray(raw)
    (0 until array.length()).map { i ->
        val obj = array.getJSONObject(i)
        ProjectColumn(obj.getString("id"), obj.getString("name"))
    }
}.getOrDefault(DEFAULT_COLUMNS)

fun columnsToJson(columns: List<ProjectColumn>): String {
    val array = JSONArray()
    for (c in columns) array.put(JSONObject().put("id", c.id).put("name", c.name))
    return array.toString()
}

fun mergeAllColumns(projectColumnsJson: List<String>): List<ProjectColumn> {
    val byId = LinkedHashMap<String, ProjectColumn>()
    for (c in DEFAULT_COLUMNS) byId[c.id] = c
    for (raw in projectColumnsJson) for (c in parseColumns(raw)) byId.putIfAbsent(c.id, c)
    return byId.values.toList()
}

fun doneColumnId(columns: List<ProjectColumn>): String? =
    columns.find { it.id == "done" }?.id ?: columns.lastOrNull()?.id

fun todoColumnId(columns: List<ProjectColumn>): String? =
    columns.find { it.id == "todo" }?.id ?: columns.firstOrNull()?.id

fun matchesLabelFilter(labelIds: List<String>, filterLabelIds: List<String>): Boolean =
    filterLabelIds.isEmpty() || labelIds.any { it in filterLabelIds }

fun parseLabelIds(raw: String?): List<String> = raw?.let {
    runCatching {
        val array = JSONArray(it)
        (0 until array.length()).map { i -> array.getString(i) }
    }.getOrDefault(emptyList())
} ?: emptyList()

fun labelIdsToJson(ids: List<String>): String? {
    if (ids.isEmpty()) return null
    val array = JSONArray()
    for (id in ids) array.put(id)
    return array.toString()
}
