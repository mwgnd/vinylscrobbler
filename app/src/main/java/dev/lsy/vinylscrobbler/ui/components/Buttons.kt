package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.ShapeSm
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsAccentOn
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsDanger
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsSurface
import androidx.compose.ui.graphics.lerp

enum class ButtonVariant { Default, Primary, Danger, DangerFilled, Retry }

@Composable
fun VsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingCancels: Boolean = false,
    onCancel: (() -> Unit)? = null,
    variant: ButtonVariant = ButtonVariant.Default,
    minHeight: Dp = 48.dp,
    fillMaxWidth: Boolean = true,
) {
    val background: Color
    val content: Color
    val border: Color
    val spinner: Color
    when (variant) {
        ButtonVariant.Default -> {
            background = VsSurface; content = VsFg; border = VsBorder; spinner = VsFg
        }
        ButtonVariant.Primary -> {
            background = VsAccent; content = VsAccentOn; border = VsAccent; spinner = VsAccentOn
        }
        ButtonVariant.Danger -> {
            background = VsSurface
            content = lerp(VsDanger, Color.Black, 0.10f)
            border = VsDanger.copy(alpha = 0.45f)
            spinner = VsDanger
        }
        ButtonVariant.Retry -> {
            background = VsSurface
            content = lerp(VsDanger, Color.Black, 0.12f)
            border = VsDanger.copy(alpha = 0.55f)
            spinner = VsDanger
        }
        ButtonVariant.DangerFilled -> {
            background = VsDanger; content = Color.White; border = VsDanger; spinner = Color.White
        }
    }

    val clickable = enabled && (!loading || loadingCancels)

    Surface(
        onClick = { if (loading && loadingCancels) (onCancel ?: onClick)() else onClick() },
        modifier = modifier.then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier),
        enabled = clickable,
        shape = ShapeSm,
        color = if (enabled) background else background.copy(alpha = 0.45f),
        contentColor = if (enabled) content else content.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, if (enabled) border else border.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.defaultMinSize(minHeight = minHeight).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                VsSpinner(modifier = Modifier.size(16.dp), color = spinner)
                Spacer(Modifier.size(10.dp))
            }
            Text(
                text = text,
                style = TextStyle(fontFamily = Inter, fontSize = 15.sp, letterSpacing = (-0.01).em, textAlign = TextAlign.Center),
            )
        }
    }
}
