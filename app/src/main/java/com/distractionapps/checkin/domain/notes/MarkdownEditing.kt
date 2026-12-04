package com.distractionapps.checkin.domain.notes

/**
 * Puerto directo de `src/lib/markdown.ts`. Funciones puras: toman el texto
 * y el caret/selección y devuelven ambos — así el editor nativo y el de
 * escritorio/web no pueden divergir en qué producen (mismo criterio que el
 * original: son compartidas entre plataformas).
 */

data class Selection(val start: Int, val end: Int)
data class EditResult(val text: String, val selection: Selection)

const val INDENT = "  "

enum class InlineMark(val token: String) { BOLD("**"), ITALIC("*"), STRIKE("~~"), CODE("`") }
enum class LinePrefix(val token: String) { H1("# "), H2("## "), QUOTE("> "), BULLET("- "), NUMBER("1. ") }

private fun lineStartAt(text: String, index: Int): Int {
    val idx = text.lastIndexOf('\n', (index - 1).coerceAtLeast(0))
    return idx + 1
}

private fun lineEndAt(text: String, index: Int): Int {
    val next = text.indexOf('\n', index)
    return if (next == -1) text.length else next
}

private val LINE_MARKER = Regex("""^(\s*)(#{1,6}\s|>\s|-\s\[[ xX]]\s|-\s|\d+\.\s)?""")

/**
 * Envuelve la selección con [mark], o lo quita si ya estaba (toggle). Sin
 * selección, se marca la línea del caret (su texto, después de cualquier
 * marcador de heading/lista). Solo una línea vacía recibe un par vacío con
 * el caret en medio.
 */
fun toggleInline(text: String, selection: Selection, mark: InlineMark): EditResult {
    val m = mark.token
    if (selection.start == selection.end) {
        val from = lineStartAt(text, selection.start)
        val to = lineEndAt(text, selection.start)
        val line = text.substring(from, to)
        val markerLength = LINE_MARKER.find(line)?.value?.length ?: 0
        val bodyStart = from + markerLength
        val bodyEnd = from + line.trimEnd().length
        if (bodyEnd > bodyStart) {
            val result = toggleInline(text, Selection(bodyStart, bodyEnd), mark)
            val lineEnd = lineEndAt(result.text, result.selection.start)
            val caret = from + result.text.substring(from, lineEnd).trimEnd().length
            return EditResult(result.text, Selection(caret, caret))
        }
    }

    val (start, end) = selection
    val selected = text.substring(start, end)
    val before = text.substring(0, start)
    val after = text.substring(end)

    if (selected.startsWith(m) && selected.endsWith(m) && selected.length >= m.length * 2) {
        val stripped = selected.substring(m.length, selected.length - m.length)
        return EditResult(before + stripped + after, Selection(start, start + stripped.length))
    }
    if (before.endsWith(m) && after.startsWith(m)) {
        return EditResult(
            before.substring(0, before.length - m.length) + selected + after.substring(m.length),
            Selection(start - m.length, end - m.length),
        )
    }

    val wrapped = m + selected + m
    val newSelection = if (selected.isNotEmpty()) {
        Selection(start + m.length, end + m.length)
    } else {
        Selection(start + m.length, start + m.length)
    }
    return EditResult(before + wrapped + after, newSelection)
}

/** Pone el prefijo en cada línea que toque la selección, o lo quita si todas ya lo tenían. */
fun toggleLinePrefix(text: String, selection: Selection, prefix: LinePrefix): EditResult {
    val from = lineStartAt(text, selection.start)
    val to = lineEndAt(text, selection.end)
    val block = text.substring(from, to)
    val lines = block.split("\n")

    val numbered = prefix == LinePrefix.NUMBER
    val prefixToken = prefix.token
    fun matches(line: String): Boolean =
        if (numbered) Regex("""^\s*\d+\.\s""").containsMatchIn(line) else line.trimStart().startsWith(prefixToken.trim() + if (prefixToken.endsWith(" ")) " " else "")

    val written = lines.filter { it.isNotBlank() }
    val allPrefixed = written.isNotEmpty() && written.all(::matches)
    val single = lines.size == 1

    val next = lines.mapIndexed { i, line ->
        if (line.isBlank() && !single) return@mapIndexed line
        val indent = Regex("""^\s*""").find(line)?.value ?: ""
        val body = line.substring(indent.length)
        if (allPrefixed) {
            val stripped = if (numbered) body.replaceFirst(Regex("""^\d+\.\s"""), "") else body.substring(prefixToken.length.coerceAtMost(body.length))
            indent + stripped
        } else {
            val bare = body.replaceFirst(Regex("""^(#{1,6}\s|>\s|-\s|\d+\.\s)"""), "")
            indent + (if (numbered) "${i + 1}. " else prefixToken) + bare
        }
    }

    val replaced = next.joinToString("\n")
    val caretOnly = selection.start == selection.end
    val newSelection = if (caretOnly) {
        Selection(from + replaced.length, from + replaced.length)
    } else {
        Selection(from, from + replaced.length)
    }
    return EditResult(text.substring(0, from) + replaced + text.substring(to), newSelection)
}

private val LIST_CONTINUE = Regex("""^( *)(- |(\d+)\. )""")

/**
 * Al pulsar Enter dentro de una lista: si la línea del marcador quedó
 * vacía, Enter la termina (quita el marcador); si no, continúa la lista
 * (numerando si es numerada). Devuelve null si no aplica (no se insertó
 * exactamente un '\n', o la línea no tenía marcador de lista).
 */
fun continueListOnNewline(oldText: String, newText: String): EditResult? {
    if (newText.length != oldText.length + 1) return null
    var i = 0
    while (i < oldText.length && oldText[i] == newText[i]) i++
    if (newText.getOrNull(i) != '\n') return null

    val lineStart = newText.lastIndexOf('\n', (i - 1).coerceAtLeast(0)) + 1
    val line = newText.substring(lineStart, i)
    val marker = LIST_CONTINUE.find(line) ?: return null

    if (line == marker.value) {
        val result = newText.substring(0, lineStart) + newText.substring(i + 1)
        return EditResult(result, Selection(lineStart, lineStart))
    }
    val numberGroup = marker.groupValues.getOrNull(3)
    val continuation = if (!numberGroup.isNullOrEmpty()) "${marker.groupValues[1]}${numberGroup.toInt() + 1}. " else marker.value
    val result = newText.substring(0, i + 1) + continuation + newText.substring(i + 1)
    val caret = i + 1 + continuation.length
    return EditResult(result, Selection(caret, caret))
}

/** Desplaza las líneas de la selección un nivel de indentación. */
fun indentLines(text: String, selection: Selection, direction: Int): EditResult {
    val from = lineStartAt(text, selection.start)
    val to = lineEndAt(text, selection.end)
    val lines = text.substring(from, to).split("\n")

    val next = lines.map { line ->
        if (direction == 1) {
            INDENT + line
        } else if (line.startsWith(INDENT)) {
            line.substring(INDENT.length)
        } else {
            line.replaceFirst(Regex("""^\s+"""), "")
        }
    }

    val replaced = next.joinToString("\n")
    return EditResult(text.substring(0, from) + replaced + text.substring(to), Selection(from, from + replaced.length))
}
