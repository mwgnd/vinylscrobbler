package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lsy.vinylscrobbler.ui.theme.RadiusSm

fun Modifier.dashedBorder(
    color: Color,
    width: Dp = 1.dp,
    radius: Dp = RadiusSm,
    dash: Dp = 6.dp,
    gap: Dp = 5.dp,
): Modifier = drawBehind {
    val w = width.toPx()
    val path = Path().apply {
        addRoundRect(
            RoundRect(
                left = w / 2f,
                top = w / 2f,
                right = size.width - w / 2f,
                bottom = size.height - w / 2f,
                cornerRadius = CornerRadius(radius.toPx()),
            )
        )
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), gap.toPx()), 0f)),
    )
}
