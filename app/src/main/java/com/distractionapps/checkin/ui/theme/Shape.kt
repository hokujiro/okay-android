package com.distractionapps.checkin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

val CheckinShapes = Shapes(
    extraSmall = RoundedCornerShape(CheckinRadius.sm),
    small = RoundedCornerShape(CheckinRadius.sm),
    medium = RoundedCornerShape(CheckinRadius.md),
    large = RoundedCornerShape(CheckinRadius.lg),
    extraLarge = RoundedCornerShape(CheckinRadius.lg),
)
