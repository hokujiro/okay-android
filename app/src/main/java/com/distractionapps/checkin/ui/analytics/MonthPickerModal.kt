package com.distractionapps.checkin.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import java.util.Calendar

private val monthLabels = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")

/** Spec (MonthPickerModal.tsx): grid de 12 meses de un año, con flechas de año. */
@Composable
fun MonthPickerModal(
    year: Int,
    selectedMonthKey: String,
    availableMonthKeys: Set<String>,
    onChangeYear: (Int) -> Unit,
    onSelect: (String) -> Unit,
    onClose: () -> Unit,
) {
    val now = remember { Calendar.getInstance() }
    val currentYear = now.get(Calendar.YEAR)
    val currentMonth = now.get(Calendar.MONTH)

    ModalCard(onDismiss = onClose, topFraction = 0.25f, maxWidth = 360.dp) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("‹", style = CheckinType.heading.copy(color = CheckinTextMuted), modifier = Modifier.clickable { onChangeYear(year - 1) })
                Text(year.toString(), style = CheckinType.heading)
                Text(
                    "›",
                    style = CheckinType.heading.copy(color = if (year >= currentYear) CheckinTextMuted.copy(alpha = 0.3f) else CheckinTextMuted),
                    modifier = Modifier.clickable(enabled = year < currentYear) { onChangeYear(year + 1) },
                )
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    for (row in 0 until 4) {
                        Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = Modifier.padding(bottom = CheckinSpacing.sm)) {
                            for (col in 0 until 3) {
                                val i = row * 3 + col
                                val monthKey = "$year-${(i + 1).toString().padStart(2, '0')}"
                                val isFuture = year > currentYear || (year == currentYear && i > currentMonth)
                                val selected = monthKey == selectedMonthKey
                                val isCurrent = year == currentYear && i == currentMonth
                                val hasData = availableMonthKeys.contains(monthKey) || isCurrent || selected
                                val disabled = isFuture || !hasData
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(if (selected) CheckinInvert else CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.md))
                                        .alpha(if (disabled) 0.35f else 1f)
                                        .clickable(enabled = !disabled) { onSelect(monthKey) }
                                        .padding(vertical = CheckinSpacing.md),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        monthLabels[i],
                                        style = CheckinType.body.copy(
                                            color = if (selected) CheckinInvertText else CheckinText,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        ),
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
