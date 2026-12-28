package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lsy.vinylscrobbler.ui.theme.Motion
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsFg2
import dev.lsy.vinylscrobbler.ui.theme.VsSurface
import dev.lsy.vinylscrobbler.ui.theme.vsTween

@Composable
fun VsIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String?,
    bordered: Boolean = true,
    size: Dp = 44.dp,
    enabled: Boolean = true,
    icon: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = vsTween(Motion.Fast),
        label = "iconbtn-scale",
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(size)
            .scale(scale)
            .semantics { contentDescription?.let { this.contentDescription = it } },
        shape = CircleShape,
        color = if (bordered) VsSurface else Color.Transparent,
        contentColor = if (enabled) VsFg2 else VsFg2.copy(alpha = 0.4f),
        border = if (bordered) BorderStroke(1.dp, VsBorder) else null,
        interactionSource = interactionSource,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { icon() }
    }
}
