package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

enum class TileSize { SM, LG }

/** Spec UI §1 (Tile.tsx): tarjeta de acceso directo, icono arriba + label/meta abajo. */
@Composable
fun Tile(
    icon: String,
    label: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    metaMono: Boolean = false,
    metaEmphasis: Boolean = false,
    size: TileSize = TileSize.SM,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
) {
    val minHeight = if (size == TileSize.LG) 120.dp else 96.dp
    val iconSize = if (size == TileSize.LG) 26.dp else 22.dp

    PressableScale(onClick = onClick, onLongClick = onLongClick, scaleTo = 0.96f, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .background(CheckinSurface, RoundedCornerShape(CheckinRadius.md))
                .padding(CheckinSpacing.md),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            AppIcon(symbol = icon, size = iconSize, tint = CheckinTextMuted)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = label,
                    style = CheckinType.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (meta != null) {
                    Text(
                        text = meta,
                        style = (if (metaMono) CheckinType.mono else CheckinType.caption).copy(
                            color = if (metaEmphasis) CheckinText else CheckinTextMuted,
                            fontWeight = if (metaEmphasis) {
                                androidx.compose.ui.text.font.FontWeight.Bold
                            } else {
                                androidx.compose.ui.text.font.FontWeight.Normal
                            },
                        ),
                        modifier = Modifier.padding(start = CheckinSpacing.xs),
                    )
                }
            }
        }
    }
}
