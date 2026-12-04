package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinType

enum class ButtonVariant { PRIMARY, SECONDARY, GHOST, DANGER }

/** Spec UI §1 (Button.tsx): sin PressableScale, solo opacidad al presionar/deshabilitar. */
@Composable
fun AppButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    enabled: Boolean = true,
    // Algo a la izquierda del texto, como la "G" de Google.
    leading: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val alphaValue = if (!enabled) 0.4f else if (pressed) 0.85f else 1f

    val (bg, fg) = when (variant) {
        ButtonVariant.PRIMARY -> CheckinInvert to CheckinInvertText
        ButtonVariant.DANGER -> CheckinDanger to CheckinInvertText
        ButtonVariant.SECONDARY -> CheckinSurface to CheckinText
        ButtonVariant.GHOST -> androidx.compose.ui.graphics.Color.Transparent to CheckinText
    }

    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .alpha(alphaValue)
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(CheckinRadius.pill))
            .then(if (variant == ButtonVariant.GHOST) Modifier.border(BorderStroke(1.dp, CheckinBorder), RoundedCornerShape(CheckinRadius.pill)) else Modifier)
            .clickable(interactionSource = interactionSource, indication = null, enabled = enabled, onClick = onClick)
            .padding(vertical = CheckinSpacing.md, horizontal = CheckinSpacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
            leading?.invoke()
            Text(text = label, style = CheckinType.body.copy(fontWeight = FontWeight.SemiBold, color = fg), textAlign = TextAlign.Center)
        }
    }
}
