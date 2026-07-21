package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.lsy.vinylscrobbler.ui.theme.VsEasing

@Composable
fun AnimatedCheck(play: Boolean, modifier: Modifier = Modifier, color: Color = Color.White) {
    val progress by animateFloatAsState(
        targetValue = if (play) 1f else 0f,
        animationSpec = tween(durationMillis = 400, delayMillis = 150, easing = VsEasing),
        label = "check-draw",
    )
    val measure = remember { PathMeasure() }
    Canvas(modifier = modifier) {
        val full = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.55f)
            lineTo(size.width * 0.43f, size.height * 0.73f)
            lineTo(size.width * 0.79f, size.height * 0.28f)
        }
        measure.setPath(full, false)
        val segment = Path()
        if (progress > 0f) measure.getSegment(0f, measure.length * progress, segment, true)
        drawPath(
            path = segment,
            color = color,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
