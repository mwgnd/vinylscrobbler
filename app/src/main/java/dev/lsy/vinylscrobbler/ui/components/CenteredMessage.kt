package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsFg

/** Fills the space of a grid that has nothing to show: a sentence, with a picture or a button. */
@Composable
fun CenteredMessage(
    text: String,
    action: String? = null,
    onAction: () -> Unit = {},
    picture: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Space.s5),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (picture != null) {
            picture()
            Spacer(Modifier.height(18.dp))
        }
        Text(
            text = text,
            style = TextStyle(fontFamily = Inter, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 23.sp, letterSpacing = (-0.02).em, color = VsFg),
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(Space.s4))
            VsButton(text = action, onClick = onAction, fillMaxWidth = false)
        }
    }
}
