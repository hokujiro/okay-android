package com.distractionapps.checkin.domain.checkins

/**
 * Puerto directo de `src/features/checkins/tagSuggest.ts`: "#" mientras se
 * escribe una nota — qué se está tecleando y qué tags ofrecer. Compartido
 * (en el original) por el editor de móvil y el de escritorio/web, para que
 * ambos ofrezcan la misma lista — aquí, única fuente de verdad del lado
 * nativo.
 */

// Caracteres que terminan un tag (misma clase que noteParser.ts).
private const val STOP_CLASS = """[^\s#.,;:!?()\[\]{}"'`]"""
private val TAG_BEFORE_CARET = Regex("""(?:^|\s)#($STOP_CLASS*)$""")

// Al menos un no-dígito, para que "#3" no cuente como tag (Obsidian coincide).
private val TAG_IN_TEXT = Regex("""(?:^|\s)#($STOP_CLASS*[^\s#.,;:!?()\[\]{}"'`\d]$STOP_CLASS*)""")

data class TagQuery(val start: Int, val query: String)

/** El #palabra justo antes del caret, si hay alguno. "# " (heading) y un "#" pegado a una palabra no cuentan. */
fun tagQueryAt(text: String, caret: Int): TagQuery? {
    if (caret < 0) return null
    val match = TAG_BEFORE_CARET.find(text.substring(0, caret)) ?: return null
    val query = match.groupValues[1]
    return TagQuery(start = caret - query.length - 1, query = query)
}

private data class TagCount(val name: String, var count: Int)

/**
 * Los tags guardados primero (en su orden), luego cada otro # ya escrito en
 * [texts], más usado primero; solo los que contienen lo tecleado. El tag
 * que se está escribiendo no se ofrece a sí mismo.
 */
fun suggestTags(saved: List<String>, texts: List<String>, query: String, limit: Int = 12): List<String> {
    val counts = LinkedHashMap<String, TagCount>()
    for (text in texts) {
        for (match in TAG_IN_TEXT.findAll(text)) {
            val name = match.groupValues[1]
            val key = name.lowercase()
            val existing = counts[key]
            if (existing != null) existing.count++ else counts[key] = TagCount(name, 1)
        }
    }
    val savedKeys = saved.map { it.lowercase() }.toSet()
    val written = counts.values
        .filter { it.name.lowercase() !in savedKeys }
        .sortedByDescending { it.count }
        .map { it.name }
    val q = query.lowercase()
    return (saved + written)
        .filter { it.lowercase().contains(q) && it.lowercase() != q }
        .take(limit)
}

data class CompletedTag(val text: String, val caret: Int)

/** Reemplaza el "#query" que se está escribiendo por el tag completo y un espacio. */
fun completeTag(text: String, at: TagQuery, name: String): CompletedTag {
    val snippet = "#$name "
    val end = at.start + 1 + at.query.length
    val newText = text.substring(0, at.start) + snippet + text.substring(end)
    return CompletedTag(newText, at.start + snippet.length)
}

/** Los tags distintos escritos en un texto, en orden de aparición. */
fun tagsInText(text: String): List<String> {
    val seen = LinkedHashMap<String, String>()
    for (match in TAG_IN_TEXT.findAll(text)) {
        val name = match.groupValues[1]
        val key = name.lowercase()
        if (!seen.containsKey(key)) seen[key] = name
    }
    return seen.values.toList()
}
