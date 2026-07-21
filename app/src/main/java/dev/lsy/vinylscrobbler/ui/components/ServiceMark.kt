package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.ui.theme.VsDiscogsMark
import dev.lsy.vinylscrobbler.ui.theme.VsKofi
import dev.lsy.vinylscrobbler.ui.theme.VsKofiOn
import dev.lsy.vinylscrobbler.ui.theme.VsLastFmMark
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsSurface

enum class ServiceKind { Discogs, LastFm, Kofi }

@Composable
fun ServiceMark(kind: ServiceKind, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val (bg, radius) = when (kind) {
        ServiceKind.Discogs -> VsDiscogsMark to 10.dp
        ServiceKind.LastFm -> VsLastFmMark to 10.dp
        ServiceKind.Kofi -> VsKofi to 12.dp
    }
    Box(
        modifier = modifier.size(size).background(bg, RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center,
    ) {
        when (kind) {
            ServiceKind.Discogs -> Text(
                text = "d.",
                color = VsSurface,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.05).em,
            )
            ServiceKind.LastFm -> Text(
                text = "fm",
                color = VsSurface,
                fontFamily = VsMono,
                fontSize = (size.value * 0.30f).sp,
                fontWeight = FontWeight.Bold,
            )
            ServiceKind.Kofi -> Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = VsKofiOn,
                modifier = Modifier.size(size * 0.52f),
            )
        }
    }
}
