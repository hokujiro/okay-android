package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinTextMuted

private val weekdayLetters = listOf("L", "M", "X", "J", "V", "S", "D")

/**
 * Grid genérico Monday-first de un mes, color por día libre (no 4 niveles
 * fijos) — spec: StatsCalendar.tsx/LabelsCalendar.tsx/NumbersCalendar.tsx,
 * que comparten exactamente esta estructura (solo cambia qué pintan dentro
 * de la celda). Dibuja el mes entero en un único Canvas (en vez de un
 * Composable por celda) para reducir el coste real de componer esta
 * pantalla, no solo la primera vez que se abre.
 */
@Composable
fun DayColorCalendar(
    daysInMonth: Int,
    firstWeekdayOffset: Int,
    modifier: Modifier = Modifier,
    selectedDay: Int? = null,
    onDayClick: ((Int) -> Unit)? = null,
    cellDraw: DrawScope.(day: Int, cellPx: Float, textMeasurer: TextMeasurer) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val gap = 3.dp
        val maxCell = 56.dp
        val cellSize = minOf(maxCell, (maxWidth - gap * 6) / 7)
        val cellRadius: Dp = minOf(CheckinRadius.sm, cellSize * 0.22f)
        val totalCells = firstWeekdayOffset + daysInMonth
        val rows = (totalCells + 6) / 7
        val textMeasurer = rememberTextMeasurer()

        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                weekdayLetters.forEach { letter ->
                    Box(modifier = Modifier.size(cellSize), contentAlignment = Alignment.Center) {
                        Text(letter, fontSize = 11.sp, color = CheckinTextMuted)
                    }
                }
            }
            Spacer(Modifier.height(gap))
            val gridHeight = cellSize * rows + gap * (rows - 1).coerceAtLeast(0)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
                    .then(
                        if (onDayClick != null) {
                            Modifier.pointerInput(daysInMonth, firstWeekdayOffset) {
                                detectTapGestures { offset ->
                                    val cellPx = cellSize.toPx()
                                    val gapPx = gap.toPx()
                                    val col = (offset.x / (cellPx + gapPx)).toInt().coerceIn(0, 6)
                                    val row = (offset.y / (cellPx + gapPx)).toInt()
                                    val day = row * 7 + col - firstWeekdayOffset + 1
                                    if (day in 1..daysInMonth) onDayClick(day)
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                val cellPx = cellSize.toPx()
                val gapPx = gap.toPx()
                val radiusPx = cellRadius.toPx()
                val borderWidthPx = 2.dp.toPx()
                val cellClip = Path().apply { addRoundRect(RoundRect(0f, 0f, cellPx, cellPx, CornerRadius(radiusPx))) }

                for (row in 0 until rows) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val day = cellIndex - firstWeekdayOffset + 1
                        if (day !in 1..daysInMonth) continue
                        val left = col * (cellPx + gapPx)
                        val top = row * (cellPx + gapPx)
                        translate(left, top) {
                            clipPath(cellClip) {
                                cellDraw(day, cellPx, textMeasurer)
                            }
                            if (day == selectedDay) {
                                drawPath(cellClip, color = CheckinAccent, style = Stroke(width = borderWidthPx))
                            }
                        }
                    }
                }
            }
        }
    }
}
