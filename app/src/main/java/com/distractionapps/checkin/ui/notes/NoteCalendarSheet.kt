package com.distractionapps.checkin.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.DayCommentEntity
import com.distractionapps.checkin.data.db.entity.NoteTagEntity
import com.distractionapps.checkin.domain.time.daysInMonth
import com.distractionapps.checkin.domain.time.firstWeekdayOffsetMondayFirst
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinOnAccent
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val weekdayLetters = listOf("L", "M", "X", "J", "V", "S", "D")

private fun shiftMonth(monthKey: String, delta: Int): String {
    val (year, month) = monthKey.split("-").map { it.toInt() }
    val cal = java.util.Calendar.getInstance()
    cal.set(year, month - 1, 1)
    cal.add(java.util.Calendar.MONTH, delta)
    return "%04d-%02d".format(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1)
}

/**
 * Spec UI (NoteCalendarSheet, dentro de DayNotePane.tsx): un mes pequeño
 * que sube desde abajo, marcando los días con algo escrito; con filtro por
 * tag opcional.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteCalendarSheet(
    selected: String,
    today: String,
    monthNotesProvider: @Composable (String) -> List<DayCommentEntity>,
    tags: List<NoteTagEntity>,
    onSelect: (String) -> Unit,
    onClose: () -> Unit,
) {
    var monthKey by remember { mutableStateOf(selected.take(7)) }
    var showTags by remember { mutableStateOf(false) }
    var filterTag by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState()

    val comments = monthNotesProvider(monthKey)
    val withNote = comments.filter { !it.deleted && it.comment.isNotBlank() }
    val matching = remember(withNote, filterTag) {
        (if (filterTag != null) withNote.filter { it.comment.contains("#$filterTag") } else withNote).map { it.date }.toSet()
    }

    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = CheckinSpacing.lg, vertical = CheckinSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
            ) {
                Box(modifier = Modifier.clickable { monthKey = shiftMonth(monthKey, -1) }) {
                    AppIcon("chevron-left", size = 20.dp, tint = CheckinTextMuted)
                }
                val monthLabel = remember(monthKey) {
                    val cal = java.util.Calendar.getInstance()
                    val (y, m) = monthKey.split("-").map { it.toInt() }
                    cal.set(y, m - 1, 1)
                    SimpleDateFormat("MMMM", Locale("es", "ES")).format(cal.time).replaceFirstChar { it.uppercase() }
                }
                Text(
                    "$monthLabel ${monthKey.take(4)}",
                    style = CheckinType.label.copy(color = CheckinText),
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Box(modifier = Modifier.clickable { monthKey = shiftMonth(monthKey, 1) }) {
                    AppIcon("chevron-right", size = 20.dp, tint = CheckinTextMuted)
                }
                Box(
                    modifier = Modifier.clickable {
                        showTags = !showTags
                        if (showTags) filterTag = null
                    },
                ) {
                    AppIcon("tag", size = 18.dp, tint = if (filterTag != null) CheckinAccent else CheckinTextMuted)
                }
            }

            if (showTags) {
                LazyRow(
                    modifier = Modifier.padding(top = CheckinSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                ) {
                    if (tags.isEmpty()) {
                        item { Text("Todavía no hay etiquetas.", style = CheckinType.caption.copy(color = CheckinTextMuted)) }
                    } else {
                        items(tags, key = { it.id }) { tag ->
                            val active = filterTag == tag.name
                            Box(
                                modifier = Modifier
                                    .background(if (active) CheckinInvert else CheckinSurface, RoundedCornerShape(999.dp))
                                    .clickable { filterTag = if (active) null else tag.name }
                                    .padding(horizontal = CheckinSpacing.md, vertical = 6.dp),
                            ) {
                                Text(
                                    "#${tag.name}",
                                    style = CheckinType.caption.copy(fontSize = 13.sp, color = if (active) CheckinOnAccent else CheckinText),
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.md)) {
                weekdayLetters.forEach { letter ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(letter, fontSize = 11.sp, color = CheckinTextMuted)
                    }
                }
            }

            val offset = remember(monthKey) { firstWeekdayOffsetMondayFirst(monthKey) }
            val days = remember(monthKey) { daysInMonth(monthKey) }
            val rows = (offset + days + 6) / 7
            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val day = cellIndex - offset + 1
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                            if (day in 1..days) {
                                val key = "$monthKey-${day.toString().padStart(2, '0')}"
                                val isSelected = key == selected
                                val isToday = key == today
                                val dimmed = filterTag != null && key !in matching
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .alpha(if (dimmed) 0.25f else 1f)
                                        .background(if (isSelected) CheckinAccent else androidx.compose.ui.graphics.Color.Transparent, CircleShape)
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(androidx.compose.foundation.BorderStroke(1.dp, CheckinAccent), CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { onSelect(key) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            day.toString(),
                                            fontSize = 13.sp,
                                            color = if (isSelected) CheckinOnAccent else CheckinText,
                                        )
                                        if (key in matching) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(if (isSelected) CheckinOnAccent else CheckinTextMuted, CircleShape),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
