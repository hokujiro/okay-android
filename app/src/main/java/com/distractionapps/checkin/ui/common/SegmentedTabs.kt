package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

data class SegmentedTab(val key: String, val label: String)

/** Spec (SegmentedTabs.tsx): switch de 2+ pestañas tipo píldora, p.ej. Alarmas/Temporizadores. */
@Composable
fun SegmentedTabs(tabs: List<SegmentedTab>, activeKey: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().background(CheckinSurface, RoundedCornerShape(CheckinRadius.pill)).padding(4.dp),
    ) {
        tabs.forEach { tab ->
            val selected = tab.key == activeKey
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(CheckinRadius.pill))
                    .background(if (selected) CheckinInvert else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onChange(tab.key) }
                    .padding(vertical = CheckinSpacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    tab.label,
                    style = CheckinType.body.copy(color = if (selected) CheckinInvertText else CheckinTextMuted, fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}
