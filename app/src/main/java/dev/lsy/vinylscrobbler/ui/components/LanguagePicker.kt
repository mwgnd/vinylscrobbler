package dev.lsy.vinylscrobbler.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.ShapePill
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsAccentOn
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsFg2

@Composable
fun LanguagePicker(
    current: LanguagePref,
    onPick: (LanguagePref) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        LanguagePref.entries.forEach { pref ->
            val selected = pref == current
            Surface(
                onClick = { onPick(pref) },
                shape = ShapePill,
                color = if (selected) VsAccent else Color.Transparent,
                border = BorderStroke(1.dp, if (selected) VsAccent else VsBorder),
                modifier = Modifier.height(34.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Text(
                        text = languagePrefLabel(pref),
                        style = TextStyle(
                            fontFamily = Inter,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) VsAccentOn else VsFg2,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun languagePrefLabel(pref: LanguagePref): String = when (pref) {
    LanguagePref.SYSTEM -> tr("System", "System")
    LanguagePref.DE -> "Deutsch"
    LanguagePref.EN -> "English"
}
