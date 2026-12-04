package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinBg
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinComplete
import com.distractionapps.checkin.ui.theme.CheckinNone
import com.distractionapps.checkin.ui.theme.CheckinPartial
import com.distractionapps.checkin.ui.theme.CheckinTextMuted

enum class DotStatus { COMPLETE, PARTIAL }

private val weekdayLettersMondayFirst = listOf("L", "M", "X", "J", "V", "S", "D")

/**
 * Spec UI §1 (DotCalendar.tsx): usado en detalle de rutina. [firstWeekdayOffset]
 * es 0=lunes..6=domingo (día de la semana del día 1 del mes).
 */
@Composable
fun DotCalendar(
    daysInMonth: Int,
    firstWeekdayOffset: Int,
    todayDayOfMonth: Int,
    statusForDay: (Int) -> DotStatus?,
    modifier: Modifier = Modifier,
    symbol: String? = null,
) {
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayLettersMondayFirst.forEach { letter ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(letter, fontSize = 11.sp, color = CheckinTextMuted)
                }
            }
        }
        val totalCells = firstWeekdayOffset + daysInMonth
        val rows = (totalCells + 6) / 7
        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val day = cellIndex - firstWeekdayOffset + 1
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (day in 1..daysInMonth) {
                            DayDot(day = day, todayDayOfMonth = todayDayOfMonth, status = statusForDay(day), symbol = symbol)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayDot(day: Int, todayDayOfMonth: Int, status: DotStatus?, symbol: String?) {
    val isToday = day == todayDayOfMonth
    val isFuture = day > todayDayOfMonth
    val fill = when {
        isFuture -> androidx.compose.ui.graphics.Color.Transparent
        status == DotStatus.COMPLETE -> CheckinComplete
        status == DotStatus.PARTIAL -> CheckinPartial
        else -> CheckinNone
    }
    val showBorder = isToday || isFuture
    val borderColor = if (isToday) CheckinAccent else CheckinBorder

    Box(
        modifier = Modifier
            .fillMaxWidth(0.68f)
            .aspectRatio(1f)
            .background(fill, CircleShape)
            .then(if (showBorder) Modifier.border(BorderStroke(1.dp, borderColor), CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (status == DotStatus.COMPLETE && symbol != null) {
            AppIcon(symbol = symbol, size = 12.dp, tint = CheckinBg)
        }
    }
}
