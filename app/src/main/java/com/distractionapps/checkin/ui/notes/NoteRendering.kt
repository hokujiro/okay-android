package com.distractionapps.checkin.ui.notes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.domain.notes.NoteMarkRange
import com.distractionapps.checkin.domain.notes.NoteMarkType
import com.distractionapps.checkin.domain.notes.parseNote
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinTextMuted

/**
 * Pinta el Markdown de la nota como se escribe (spec: `noteParser.ts` +
 * `markdownStyle` de DayNotePane.tsx). Las marcas de sintaxis se ocultan
 * (tamaño casi cero + transparente, mismo truco que el original con
 * `emoji`/`mention-report`) salvo en la línea del caret, donde se muestran
 * atenuadas.
 */
fun noteAnnotatedString(text: String, ranges: List<NoteMarkRange>): AnnotatedString = AnnotatedString.Builder(text).apply {
    for (range in ranges) {
        val end = (range.start + range.length).coerceIn(0, text.length)
        val start = range.start.coerceIn(0, end)
        if (start >= end) continue
        val style = when (range.type) {
            NoteMarkType.SYNTAX_HIDDEN -> SpanStyle(fontSize = 1.sp, color = Color.Transparent)
            NoteMarkType.SYNTAX_SHOWN -> SpanStyle(color = CheckinTextMuted)
            NoteMarkType.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
            NoteMarkType.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
            NoteMarkType.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
            NoteMarkType.CODE -> SpanStyle(fontFamily = FontFamily.Monospace, color = CheckinAccent, background = CheckinSurface)
            NoteMarkType.HEADING -> SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold)
            NoteMarkType.TAG -> SpanStyle(color = CheckinAccent)
        }
        addStyle(style, start, end)
    }
}.toAnnotatedString()

/**
 * [revealLine] es la línea del caret (-1 si hay selección, no solo caret).
 * No cambia la longitud del texto (las marcas se ocultan encogiéndolas, no
 * quitándolas), así que el mapeo de offsets es 1:1 — a diferencia de la
 * librería original, no hace falta un parser worklet aparte.
 */
class NoteVisualTransformation(private val revealLine: Int) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val ranges = parseNote(text.text, revealLine)
        return TransformedText(noteAnnotatedString(text.text, ranges), OffsetMapping.Identity)
    }
}
