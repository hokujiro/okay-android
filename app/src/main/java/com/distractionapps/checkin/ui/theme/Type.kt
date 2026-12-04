package com.distractionapps.checkin.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Tokens de src/theme/theme.ts: title/heading/body/label/caption + mono/monoLarge.
object CheckinType {
    val title = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, color = CheckinText)
    val heading = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = CheckinText)
    val body = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, color = CheckinText)
    val label = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = CheckinTextMuted)
    val caption = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, color = CheckinTextMuted)
    val mono = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, fontFamily = FontFamily.Monospace, color = CheckinText)
    val monoLarge = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = CheckinText)
}
