package com.distractionapps.checkin.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.NoteTagEntity
import com.distractionapps.checkin.ui.common.SideDrawer
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec UI (TagDrawer, dentro de DayNotePane.tsx): panel con los tags ya guardados. */
@OptIn(ExperimentalComposeUiApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TagDrawer(
    visible: Boolean,
    tags: List<NoteTagEntity>,
    onPick: (NoteTagEntity) -> Unit,
    onCreate: () -> Unit,
    onRemove: (NoteTagEntity) -> Unit,
    onClose: () -> Unit,
) {
    SideDrawer(visible = visible, title = "Etiquetas", icon = "tag", onClose = onClose, maxWidthCap = 260.dp, widthFraction = 0.7f) {
        Column {
            Text(
                "+ Nueva etiqueta",
                style = CheckinType.caption.copy(fontSize = 13.sp, color = CheckinTextMuted),
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = onCreate)
                    .padding(vertical = CheckinSpacing.sm),
            )
            tags.forEach { tag ->
                Text(
                    "#${tag.name}",
                    style = CheckinType.caption.copy(fontSize = 13.sp, color = CheckinText),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CheckinSurface, RoundedCornerShape(CheckinRadius.sm))
                        .combinedClickable(onClick = { onPick(tag) }, onLongClick = { onRemove(tag) })
                        .padding(vertical = CheckinSpacing.sm, horizontal = CheckinSpacing.md),
                )
            }
            if (tags.isNotEmpty()) {
                Text(
                    "Mantén pulsada una para quitarla.",
                    style = CheckinType.caption.copy(color = CheckinTextMuted),
                    modifier = Modifier.padding(top = CheckinSpacing.sm),
                )
            }
        }
    }
}
