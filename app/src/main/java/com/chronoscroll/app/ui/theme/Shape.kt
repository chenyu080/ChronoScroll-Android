package com.chronoscroll.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val ChronoCardCornerRadius = 16.dp
val ChronoCardShape = RoundedCornerShape(ChronoCardCornerRadius)

val ChronoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = ChronoCardShape,
    large = ChronoCardShape,
    extraLarge = RoundedCornerShape(24.dp)
)
