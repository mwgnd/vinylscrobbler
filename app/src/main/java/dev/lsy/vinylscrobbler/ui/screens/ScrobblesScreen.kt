package dev.lsy.vinylscrobbler.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lsy.vinylscrobbler.domain.model.Scrobble
import dev.lsy.vinylscrobbler.i18n.LocalLang
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.components.CountChip
import dev.lsy.vinylscrobbler.ui.components.VsIconButton
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsBorderSoft
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted
import dev.lsy.vinylscrobbler.ui.vsViewModel
import dev.lsy.vinylscrobbler.util.formatRelativeDetailed

@Composable
fun ScrobblesScreen(
    onBack: () -> Unit,
    viewModel: ScrobblesViewModel = vsViewModel { locator, _ ->
        ScrobblesViewModel(locator.scrobbleRepository)
    },
) {
    val scrobbles by viewModel.scrobbles.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = VsBg.copy(alpha = 0.92f),
        ) {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VsIconButton(onClick = onBack, bordered = false, size = 46.dp, contentDescription = "Zurück") {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = VsFg, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr("Letzte Scrobbles", "Recent Scrobbles"),
                    style = TextStyle(fontFamily = Inter, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, color = VsFg),
                )
                Spacer(Modifier.weight(1f))
                CountChip("${scrobbles.size}")
            }
        }

        if (scrobbles.isEmpty()) {
            ScrobblesEmpty()
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(scrobbles, key = { "${it.timestamp}-${it.track}" }) { scrobble ->
                    ScrobbleRow(scrobble)
                    HorizontalDivider(color = VsBorderSoft, thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
private fun ScrobbleRow(scrobble: Scrobble) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.s4, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = scrobble.track,
                style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = VsFg),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = scrobble.artist,
                style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = VsMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = formatRelativeDetailed(scrobble.timestamp, LocalLang.current),
            style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, letterSpacing = 0.04.em, color = VsMuted),
        )
    }
}

@Composable
private fun ScrobblesEmpty() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Space.s5),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(74.dp).border(2.dp, VsBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = VsMuted, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = tr("Noch keine Scrobbles", "No scrobbles yet"),
            style = TextStyle(fontFamily = Inter, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, color = VsFg),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr("Scrobble eine Platte — danach tauchen die Tracks hier auf.", "Scrobble a record — its tracks will show up here."),
            style = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = VsMuted),
        )
    }
}
