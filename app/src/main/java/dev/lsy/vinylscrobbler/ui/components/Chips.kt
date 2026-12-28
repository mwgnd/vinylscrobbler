package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.ui.theme.ShapePill
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted

/** For the exception that has to stand out, such as the demo. Normal states and counts are plain text. */
@Composable
fun StatePill(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .border(1.dp, VsBorder, ShapePill)
            .background(VsBg, ShapePill)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, letterSpacing = 0.06.em, color = VsMuted),
        maxLines = 1,
    )
}
