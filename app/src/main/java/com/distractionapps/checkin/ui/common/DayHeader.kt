package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Spec UI §1 (DayHeader.tsx): cabecera de Hoy/To-do. */
@Composable
fun DayHeader(
    modifier: Modifier = Modifier,
    dateOnly: Boolean = false,
    onAdd: (() -> Unit)? = null,
    onLog: (() -> Unit)? = null,
    bottomPadding: androidx.compose.ui.unit.Dp? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val locale = remember { Locale("es", "ES") }
    val now = remember { Date() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomPadding ?: if (dateOnly) CheckinSpacing.sm else CheckinSpacing.lg),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        if (dateOnly) {
            val weekdayLong = remember { SimpleDateFormat("EEEE", locale).format(now) }
            val dayNum = remember { SimpleDateFormat("d", locale).format(now) }
            Text("$weekdayLong · $dayNum", style = CheckinType.label.copy(color = CheckinTextMuted))
        } else {
            Column {
                val weekday = remember { SimpleDateFormat("EEEE", locale).format(now) }
                val dayMonth = remember { SimpleDateFormat("d MMM", locale).format(now) }
                Text(weekday, style = CheckinType.body.copy(color = CheckinTextMuted))
                Text(dayMonth, style = CheckinType.title)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
                if (onLog != null) {
                    PressableScale(onClick = onLog, scaleTo = 0.9f) {
                        Text("Log →", style = CheckinType.body.copy(color = CheckinTextMuted))
                    }
                }
                trailing?.invoke()
                if (onAdd != null) {
                    PressableScale(onClick = onAdd, scaleTo = 0.85f) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .border(BorderStroke(1.dp, CheckinTextMuted), RoundedCornerShape(CheckinRadius.sm)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon("plus", size = 16.dp, tint = CheckinText)
                        }
                    }
                }
            }
        }
    }
}
