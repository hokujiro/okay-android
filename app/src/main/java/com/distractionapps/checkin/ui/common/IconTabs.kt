package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText

data class IconTabOption(val key: String, val icon: String, val label: String? = null)

/** Spec UI §1 (IconTabs.tsx): switch compacto de 2+ opciones. */
@Composable
fun IconTabs(options: List<IconTabOption>, selectedKey: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, withLabels: Boolean = false) {
    Row(modifier = modifier.background(CheckinSurface, RoundedCornerShape(CheckinRadius.pill)).padding(3.dp)) {
        options.forEach { option ->
            val selected = option.key == selectedKey
            Row(
                modifier = Modifier
                    .background(if (selected) CheckinSurfaceElevated else Color.Transparent, RoundedCornerShape(CheckinRadius.pill))
                    .clickable { onSelect(option.key) }
                    .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppIcon(option.icon, size = 14.dp, tint = CheckinText)
                if (withLabels && option.label != null) {
                    Text(option.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CheckinText)
                }
            }
        }
    }
}
