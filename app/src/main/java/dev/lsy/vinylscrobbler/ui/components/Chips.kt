package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.ui.theme.ShapePill
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsDanger
import dev.lsy.vinylscrobbler.ui.theme.VsFg2
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted
import dev.lsy.vinylscrobbler.ui.theme.VsSuccess
import dev.lsy.vinylscrobbler.ui.theme.VsSurface

enum class PillTone { Neutral, Success, Danger }

@Composable
fun StatePill(text: String, tone: PillTone = PillTone.Neutral, modifier: Modifier = Modifier) {
    val fg: Color
    val border: Color
    val bg: Color
    when (tone) {
        PillTone.Neutral -> { fg = VsMuted; border = VsBorder; bg = VsBg }
        PillTone.Success -> { fg = VsSuccess; border = VsSuccess.copy(alpha = 0.40f); bg = VsSuccess.copy(alpha = 0.07f) }
        PillTone.Danger -> { fg = VsDanger; border = VsDanger.copy(alpha = 0.40f); bg = VsDanger.copy(alpha = 0.06f) }
    }
    PillText(text = text, fg = fg, border = border, bg = bg, fontSize = 10.5.sp, padV = 4.dp, padH = 9.dp, modifier = modifier)
}

@Composable
fun MetaChip(text: String, modifier: Modifier = Modifier) {
    PillText(text = text, fg = VsFg2, border = VsBorder, bg = VsSurface, fontSize = 10.5.sp, padV = 5.dp, padH = 10.dp, modifier = modifier)
}

@Composable
fun CountChip(text: String, modifier: Modifier = Modifier) {
    PillText(text = text, fg = VsFg2, border = VsBorder, bg = VsSurface, fontSize = 11.sp, padV = 4.dp, padH = 9.dp, modifier = modifier)
}

@Composable
private fun PillText(
    text: String,
    fg: Color,
    border: Color,
    bg: Color,
    fontSize: TextUnit,
    padV: androidx.compose.ui.unit.Dp,
    padH: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier
            .border(1.dp, border, ShapePill)
            .background(bg, ShapePill)
            .padding(horizontal = padH, vertical = padV),
        style = TextStyle(fontFamily = VsMono, fontSize = fontSize, letterSpacing = 0.06.em, color = fg),
        maxLines = 1,
    )
}
