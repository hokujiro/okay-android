package com.distractionapps.checkin.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.repository.NoteFontId
import com.distractionapps.checkin.domain.notes.InlineMark
import com.distractionapps.checkin.domain.notes.LinePrefix
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

sealed interface FormatAction {
    data class Inline(val mark: InlineMark) : FormatAction
    data class Line(val prefix: LinePrefix) : FormatAction
    data class Indent(val direction: Int) : FormatAction
}

private data class FormatButton(val key: String, val icon: String, val label: String, val action: FormatAction)

// Agrupados como se alcanzan: énfasis, luego forma de bloque, luego profundidad (spec NoteFormatBar.tsx).
private val FORMAT_GROUPS: List<List<FormatButton>> = listOf(
    listOf(
        FormatButton("bold", "bold", "Negrita", FormatAction.Inline(InlineMark.BOLD)),
        FormatButton("italic", "italic", "Cursiva", FormatAction.Inline(InlineMark.ITALIC)),
        FormatButton("strike", "minus", "Tachado", FormatAction.Inline(InlineMark.STRIKE)),
        FormatButton("code", "code", "Código", FormatAction.Inline(InlineMark.CODE)),
    ),
    listOf(
        FormatButton("h1", "type", "Título", FormatAction.Line(LinePrefix.H1)),
        FormatButton("h2", "minimize-2", "Subtítulo", FormatAction.Line(LinePrefix.H2)),
        FormatButton("quote", "message-square", "Cita", FormatAction.Line(LinePrefix.QUOTE)),
    ),
    listOf(
        FormatButton("bullets", "list", "Viñetas", FormatAction.Line(LinePrefix.BULLET)),
        FormatButton("numbers", "hash", "Numerada", FormatAction.Line(LinePrefix.NUMBER)),
        FormatButton("indent", "corner-down-right", "Más sangría", FormatAction.Indent(1)),
        FormatButton("outdent", "corner-down-left", "Menos sangría", FormatAction.Indent(-1)),
    ),
)

/** Spec UI (NoteFormatBar.tsx): tira horizontal, una línea, scrollea en vez de envolver. */
@Composable
fun NoteFormatBar(onFormat: (FormatAction) -> Unit, fontId: NoteFontId, onChangeFont: (NoteFontId) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(end = CheckinSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
    ) {
        FORMAT_GROUPS.forEachIndexed { groupIndex, group ->
            if (groupIndex > 0) Divider()
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                group.forEach { button ->
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { onFormat(button.action) },
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(button.icon, size = 15.dp, tint = CheckinTextMuted)
                    }
                }
            }
        }

        Divider()

        NoteFontId.entries.forEach { font ->
            val selected = font == fontId
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .background(if (selected) CheckinSurfaceElevated else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(CheckinRadius.sm))
                    .clickable { onChangeFont(font) }
                    .padding(horizontal = CheckinSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    "Aa",
                    fontFamily = font.family,
                    fontSize = 14.sp,
                    color = if (selected) CheckinText else CheckinTextMuted,
                )
                Text(
                    font.label,
                    style = CheckinType.caption.copy(fontSize = 11.sp, color = if (selected) CheckinText else CheckinTextMuted),
                )
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(modifier = Modifier.width(1.dp).height(18.dp).background(CheckinBorder))
}
