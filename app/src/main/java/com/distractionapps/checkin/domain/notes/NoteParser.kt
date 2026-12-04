package com.distractionapps.checkin.domain.notes

/**
 * Puerto directo de `src/features/checkins/noteParser.ts`: qué estilo va
 * dónde, línea por línea. Mismas marcas que el editor web
 * (`lib/markdownChunks.ts`): "**bold**", "*italic*", "~~strike~~", "`code`",
 * "# "/"## " (heading), #tags. Las marcas de sintaxis se ocultan (como en
 * Obsidian) salvo en [revealLine] (la línea del caret), donde se muestran
 * atenuadas — ahí sí se pueden ver y borrar.
 */
enum class NoteMarkType { SYNTAX_SHOWN, SYNTAX_HIDDEN, BOLD, ITALIC, STRIKETHROUGH, CODE, HEADING, TAG }

data class NoteMarkRange(val type: NoteMarkType, val start: Int, val length: Int)

private data class InlineMarker(val token: String, val type: NoteMarkType)

// Más largo primero, para que "**" gane sobre "*".
private val INLINE_MARKERS = listOf(
    InlineMarker("**", NoteMarkType.BOLD),
    InlineMarker("~~", NoteMarkType.STRIKETHROUGH),
    InlineMarker("`", NoteMarkType.CODE),
    InlineMarker("*", NoteMarkType.ITALIC),
)

// Igual regla que tagSuggest.kt: al menos un no-dígito, para que "#3" no cuente como tag.
private val TAG_REGEX = Regex("""(^|\s)(#[^\s#.,;:!?()\[\]{}"'`]*[^\s#.,;:!?()\[\]{}"'`\d][^\s#.,;:!?()\[\]{}"'`]*)""")
private val LIST_MARKER = Regex("""^(\s*)(- \[[ xX]\] |[-*+] |\d+[.)] |> )""")
private val CHECKED_BOX = Regex("""\[[xX]\]""")

private fun mark(ranges: MutableList<NoteMarkRange>, start: Int, length: Int, shown: Boolean) {
    ranges.add(NoteMarkRange(if (shown) NoteMarkType.SYNTAX_SHOWN else NoteMarkType.SYNTAX_HIDDEN, start, length))
}

fun parseNote(input: String, revealLine: Int = -1): List<NoteMarkRange> {
    val ranges = mutableListOf<NoteMarkRange>()
    var lineStart = 0
    val lines = input.split("\n")

    for (n in lines.indices) {
        val line = lines[n]
        val shown = n == revealLine
        var body = 0

        val heading = if (line.startsWith("## ")) 3 else if (line.startsWith("# ")) 2 else 0
        if (heading > 0) {
            mark(ranges, lineStart, heading, shown)
            ranges.add(NoteMarkRange(NoteMarkType.HEADING, lineStart, line.length))
            body = heading
        } else {
            val markerMatch = LIST_MARKER.find(line)
            if (markerMatch != null) {
                val indent = markerMatch.groupValues[1]
                val markerToken = markerMatch.groupValues[2]
                ranges.add(NoteMarkRange(NoteMarkType.SYNTAX_SHOWN, lineStart + indent.length, markerToken.length))
                body = markerMatch.value.length
                if (CHECKED_BOX.containsMatchIn(markerToken) && line.length > body) {
                    ranges.add(NoteMarkRange(NoteMarkType.STRIKETHROUGH, lineStart + body, line.length - body))
                }
            }
        }

        var i = body
        while (i < line.length) {
            var hit: InlineMarker? = null
            for (m in INLINE_MARKERS) {
                if (line.startsWith(m.token, i)) {
                    hit = m
                    break
                }
            }
            val close = if (hit != null) line.indexOf(hit.token, i + hit.token.length) else -1
            if (hit == null || close < 0) {
                i++
                continue
            }
            val inner = close - i - hit.token.length
            mark(ranges, lineStart + i, hit.token.length, shown)
            if (inner > 0) ranges.add(NoteMarkRange(hit.type, lineStart + i + hit.token.length, inner))
            mark(ranges, lineStart + close, hit.token.length, shown)
            i = close + hit.token.length
        }

        if (heading == 0) {
            for (match in TAG_REGEX.findAll(line)) {
                val leading = match.groupValues[1]
                val tagToken = match.groupValues[2]
                ranges.add(NoteMarkRange(NoteMarkType.TAG, lineStart + match.range.first + leading.length, tagToken.length))
            }
        }

        lineStart += line.length + 1
    }

    return ranges.sortedWith(compareBy({ it.start }, { -it.length }))
}
