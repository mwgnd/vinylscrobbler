package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsAccentOn
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsMono

@Composable
fun VinylDisc(modifier: Modifier = Modifier, label: String = "33⅓ RPM") {
    val transition = rememberInfiniteTransition(label = "vinyl")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(9000, easing = LinearEasing)),
        label = "vinyl-angle",
    )
    val grooveA = Color(0xFF14171D)
    val grooveB = Color(0xFF232733)
    val accent = VsAccent
    val bg = VsBg

    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outer = minOf(cx, cy)
            rotate(angle, Offset(cx, cy)) {
                drawCircle(grooveA, radius = outer, center = Offset(cx, cy))
                var r = outer
                var i = 0
                while (r > outer * 0.36f) {
                    drawCircle(if (i % 2 == 0) grooveA else grooveB, radius = r, center = Offset(cx, cy))
                    r -= maxOf(outer * 0.018f, 1.4f)
                    i++
                }
                drawCircle(Color(0x14FFFFFF), radius = outer, center = Offset(cx, cy), style = Stroke(width = outer * 0.012f))
                drawCircle(accent, radius = outer * 0.34f, center = Offset(cx, cy))
                drawCircle(bg, radius = outer * 0.34f * 0.14f, center = Offset(cx, cy))
            }
        }
        Text(
            text = label,
            modifier = Modifier.graphicsLayer { rotationZ = angle },
            style = TextStyle(
                fontFamily = VsMono,
                fontSize = 7.sp,
                letterSpacing = 0.08.em,
                color = VsAccentOn,
            ),
        )
    }
}
