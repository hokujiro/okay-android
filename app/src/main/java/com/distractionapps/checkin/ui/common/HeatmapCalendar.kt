package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.ui.theme.CheckinNone
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinText

/** Spec UI §1 (HeatmapCalendar.tsx): 4 niveles fijos, celda medida dinámicamente. */
val HeatmapLevelColors = listOf(Color(0xFF2A2A2C), Color(0xFF4A4A4C), Color(0xFF8E8E93), Color(0xFFF2F2F2))

private val weekdayLettersMondayFirstPublic = listOf("L", "M", "X", "J", "V", "S", "D")

@Composable
fun HeatmapCalendar(
    daysInMonth: Int,
    firstWeekdayOffset: Int,
    levelForDay: (Int) -> Int?,
    modifier: Modifier = Modifier,
    captionForDay: ((Int) -> String?)? = null,
    symbolsForDay: ((Int) -> List<String>)? = null,
    todayDayOfMonth: Int? = null,
    selectedDay: Int? = null,
    onDayClick: ((Int) -> Unit)? = null,
) {
    BoxWithConstraints(modifier = modifier) {
        val gap = 3.dp
        val maxCell = 56.dp
        val cellSize = minOf(maxCell, (maxWidth - gap * 6) / 7)
        val cellRadius: Dp = minOf(CheckinRadius.sm, cellSize * 0.22f)
        val totalCells = firstWeekdayOffset + daysInMonth
        val rows = (totalCells + 6) / 7

        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                weekdayLettersMondayFirstPublic.forEach { letter ->
                    Box(modifier = Modifier.size(cellSize), contentAlignment = Alignment.Center) {
                        Text(letter, fontSize = 11.sp, color = com.distractionapps.checkin.ui.theme.CheckinTextMuted)
                    }
                }
            }
            Spacer(Modifier.height(gap))
            for (row in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val day = cellIndex - firstWeekdayOffset + 1
                        if (day in 1..daysInMonth) {
                            HeatCell(
                                day = day,
                                cellSize = cellSize,
                                cellRadius = cellRadius,
                                level = levelForDay(day),
                                caption = captionForDay?.invoke(day),
                                symbols = symbolsForDay?.invoke(day) ?: emptyList(),
                                isToday = day == todayDayOfMonth,
                                isSelected = day == selectedDay,
                                onClick = { onDayClick?.invoke(day) },
                            )
                        } else {
                            Box(Modifier.size(cellSize))
                        }
                    }
                }
                if (row != rows - 1) Spacer(Modifier.height(gap))
            }
        }
    }
}

@Composable
private fun HeatCell(
    day: Int,
    cellSize: Dp,
    cellRadius: Dp,
    level: Int?,
    caption: String?,
    symbols: List<String>,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val bg = level?.let { HeatmapLevelColors.getOrNull(it) } ?: CheckinNone
    val showBorder = isToday || isSelected
    val borderColor = if (isSelected) CheckinText else CheckinAccent

    Box(
        modifier = Modifier
            .size(cellSize)
            .background(bg, RoundedCornerShape(cellRadius))
            .then(if (showBorder) Modifier.border(BorderStroke(1.dp, borderColor), RoundedCornerShape(cellRadius)) else Modifier)
            .clickable(onClick = onClick)
            .padding(2.dp),
    ) {
        Text(day.toString(), fontSize = 10.sp, color = CheckinText, modifier = Modifier.align(Alignment.TopStart))
        if (caption != null) {
            Text(caption, fontSize = 9.sp, color = CheckinText, modifier = Modifier.align(Alignment.BottomStart))
        }
        if (symbols.isNotEmpty()) {
            Row(modifier = Modifier.align(Alignment.BottomEnd)) {
                val shown = symbols.take(5)
                shown.forEach { symbol -> AppIcon(symbol = symbol, size = 9.dp, tint = CheckinText) }
                if (symbols.size > 5) {
                    Text("+${symbols.size - 5}", fontSize = 9.sp, color = CheckinText)
                }
            }
        }
    }
}
