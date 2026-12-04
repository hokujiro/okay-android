package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.ui.theme.CheckinBg
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted

data class BottomNavItem(val key: String, val icon: String, val label: String)

/** Spec UI §1 (BottomNav.tsx): barra custom, NO NavigationBar de Material. Sin ripple, sin indicador. */
@Composable
fun BottomNav(items: List<BottomNavItem>, activeKey: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().background(CheckinBg)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(CheckinBorder))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(top = CheckinSpacing.sm, bottom = CheckinSpacing.sm),
        ) {
            items.forEach { item ->
                val active = item.key == activeKey
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = { onSelect(item.key) })
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    AppIcon(item.icon, size = 20.dp, tint = if (active) CheckinText else CheckinTextMuted)
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) CheckinText else CheckinTextMuted,
                    )
                }
            }
        }
    }
}
