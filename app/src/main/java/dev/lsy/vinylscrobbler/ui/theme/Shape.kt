package dev.lsy.vinylscrobbler.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val RadiusSm = 10.dp
val RadiusMd = 16.dp
val RadiusLg = 24.dp
val RadiusPill = 100.dp

val ShapeSm = RoundedCornerShape(RadiusSm)
val ShapeMd = RoundedCornerShape(RadiusMd)
val ShapeLg = RoundedCornerShape(RadiusLg)
val ShapePill = RoundedCornerShape(RadiusPill)

val VinylShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = ShapeSm,
    medium = ShapeMd,
    large = ShapeLg,
    extraLarge = ShapeLg,
)
