package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsFg

@Composable
fun VsWordmark(modifier: Modifier = Modifier, nameSize: Dp = 17.dp, dotSize: Dp = 22.dp) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        WordmarkDot(Modifier.size(dotSize))
        Spacer(Modifier.width(10.dp))
        Text(
            text = "VinylScrobbler",
            style = TextStyle(
                fontFamily = Inter,
                fontSize = nameSize.value.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.02).em,
                color = VsFg,
            ),
        )
    }
}

@Composable
private fun WordmarkDot(modifier: Modifier = Modifier) {
    val accent = VsAccent
    val bg = VsBg
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val c = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color(0xFF171A20), radius = r, center = c)
        drawCircle(Color(0xFF242833), radius = r * 0.7f, center = c)
        drawCircle(Color(0xFF171A20), radius = r * 0.45f, center = c)
        drawCircle(accent, radius = r * 0.26f, center = c)
        drawCircle(bg, radius = r * 0.08f, center = c)
    }
}
