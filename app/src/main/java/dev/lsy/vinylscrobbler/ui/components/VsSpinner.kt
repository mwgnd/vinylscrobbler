package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lsy.vinylscrobbler.ui.theme.VsAccent

@Composable
fun VsSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    color: Color = VsAccent,
    strokeWidth: Dp = 2.dp,
) {
    CircularProgressIndicator(
        modifier = modifier.size(size),
        color = color,
        strokeWidth = strokeWidth,
        trackColor = color.copy(alpha = 0.25f),
    )
}
