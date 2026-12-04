package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinType

data class PillTabItem(val id: String, val label: String)

/**
 * Spec UI §1 (PillTabs.tsx). DESVIACIÓN DOCUMENTADA: el reorder por
 * long-press+drag horizontal no está implementado todavía, solo
 * selección por tap y auto-scroll al activo.
 */
@Composable
fun PillTabs(
    items: List<PillTabItem>,
    activeId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    onAdd: (() -> Unit)? = null,
    compact: Boolean = false,
    height: Dp = if (compact) 30.dp else 44.dp,
) {
    val listState = rememberLazyListState()
    val activeIndex = items.indexOfFirst { it.id == activeId }
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) listState.animateScrollToItem(activeIndex)
    }
    val tabHeight = height
    val small = tabHeight < 40.dp

    LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = modifier) {
        items(items, key = { it.id }) { tab ->
            val selected = tab.id == activeId
            Box(
                modifier = Modifier
                    .height(tabHeight)
                    .background(if (selected) CheckinInvert else CheckinSurface, RoundedCornerShape(CheckinRadius.pill))
                    .clickable { onSelect(tab.id) }
                    .padding(horizontal = if (small) CheckinSpacing.md else CheckinSpacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tab.label,
                    style = (if (small) CheckinType.label else CheckinType.body).copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) CheckinInvertText else CheckinText,
                    ),
                )
            }
        }
        if (onAdd != null) {
            item {
                Box(
                    modifier = Modifier
                        .size(tabHeight)
                        .border(BorderStroke(1.dp, CheckinBorder), CircleShape)
                        .clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", style = CheckinType.body.copy(color = CheckinText))
                }
            }
        }
    }
}
