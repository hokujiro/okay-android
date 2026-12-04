package com.distractionapps.checkin.ui.notes

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.data.repository.NoteFontId
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec UI (FormatSheet, dentro de DayNotePane.tsx): hoja de formato, se queda abierta mientras se toca. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormatSheet(
    onClose: () -> Unit,
    onFormat: (FormatAction) -> Unit,
    fontId: NoteFontId,
    onChangeFont: (NoteFontId) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = CheckinSpacing.lg, vertical = CheckinSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Formato", style = CheckinType.heading, modifier = Modifier.weight(1f))
            PressableScale(onClick = onClose, scaleTo = 0.9f) {
                AppIcon("x", size = 20.dp, tint = CheckinTextMuted)
            }
        }
        NoteFormatBar(
            onFormat = onFormat,
            fontId = fontId,
            onChangeFont = onChangeFont,
            modifier = Modifier.padding(horizontal = CheckinSpacing.lg, vertical = CheckinSpacing.lg),
        )
    }
}
