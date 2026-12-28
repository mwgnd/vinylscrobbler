package dev.lsy.vinylscrobbler.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lsy.vinylscrobbler.data.NO_SIDE
import dev.lsy.vinylscrobbler.data.repository.CollectionTracklistSource
import dev.lsy.vinylscrobbler.data.repository.SearchTracklistSource
import dev.lsy.vinylscrobbler.domain.model.HitKind
import dev.lsy.vinylscrobbler.domain.model.Side
import dev.lsy.vinylscrobbler.domain.model.Track
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.components.AnimatedCheck
import dev.lsy.vinylscrobbler.ui.components.CoverArt
import dev.lsy.vinylscrobbler.ui.components.MetaChip
import dev.lsy.vinylscrobbler.ui.components.MiniCover
import dev.lsy.vinylscrobbler.ui.components.VsButton
import dev.lsy.vinylscrobbler.ui.components.VsIconButton
import dev.lsy.vinylscrobbler.ui.components.VsSpinner
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.Motion
import dev.lsy.vinylscrobbler.ui.theme.RadiusSm
import dev.lsy.vinylscrobbler.ui.theme.ShapeSm
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsAccentOn
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsEasing
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsFg2
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted
import dev.lsy.vinylscrobbler.ui.theme.VsSurface
import dev.lsy.vinylscrobbler.ui.theme.VsDanger
import dev.lsy.vinylscrobbler.ui.theme.VsSuccess
import dev.lsy.vinylscrobbler.ui.theme.vsTween
import dev.lsy.vinylscrobbler.ui.vsViewModel

/** What the tracklist was opened from: a record of the collection or a search hit. */
sealed interface TracklistOrigin {
    data class Collection(val recordId: Long) : TracklistOrigin
    data class Search(val kind: HitKind, val id: Long) : TracklistOrigin
}

@Composable
fun TracklistScreen(
    origin: TracklistOrigin,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: TracklistViewModel = vsViewModel { locator, handle ->
        val source = when (origin) {
            is TracklistOrigin.Collection -> CollectionTracklistSource(origin.recordId, locator.collectionRepository)
            is TracklistOrigin.Search -> SearchTracklistSource(origin.kind, origin.id, locator.searchRepository)
        }
        TracklistViewModel(source, locator.scrobbleRepository, locator.settingsRepository)
    },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val record = state.record

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.recordGone.collect { onBack() }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TracklistAppBar(onBack = onBack, onOpenSettings = onOpenSettings)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Space.s4, vertical = 12.dp),
            ) {
                if (record != null) {
                    Row(verticalAlignment = Alignment.Top) {
                        CoverArt(
                            coverUrl = record.coverUrl,
                            coverStyle = record.coverStyle,
                            title = record.title,
                            artist = record.artist,
                            modifier = Modifier.size(104.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Spacer(Modifier.height(2.dp))
                            Text(record.title, style = TextStyle(fontFamily = Inter, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 25.sp, letterSpacing = (-0.03).em, color = VsFg))
                            Spacer(Modifier.height(4.dp))
                            Text(record.artist.uppercase(), style = TextStyle(fontFamily = VsMono, fontSize = 11.sp, letterSpacing = 0.06.em, color = VsMuted))
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
                                MetaChip("${record.trackCount} TRACKS")
                                if (!record.format.isNullOrBlank()) MetaChip(record.format)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                if (state.loading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = Space.s6), contentAlignment = Alignment.Center) {
                        VsSpinner(size = 28.dp)
                    }
                } else if (state.tracksMissing) {
                    TracksMissing(limitReached = state.limitReached, onRetry = viewModel::retry)
                } else if (record != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (state.allSelected) tr("Ganze Platte gewählt", "Full record selected") else tr("Ganze Platte auswählen", "Select full record"),
                            style = TextStyle(fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = VsFg2),
                        )
                        Surface(onClick = viewModel::toggleAll, color = Color.Transparent, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = if (state.allSelected) tr("Auswahl aufheben", "Clear selection") else tr("Alle wählen", "Select all"),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                style = TextStyle(fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = VsAccent),
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.s2))

                    var firstOfSide = 0
                    record.sides.forEach { side ->
                        val indices = firstOfSide until firstOfSide + side.tracks.size
                        firstOfSide += side.tracks.size
                        SideHeader(side = side, allSelected = indices.all { it in state.selected }, onToggle = { viewModel.toggle(indices) })
                        side.tracks.zip(indices).forEach { (track, index) ->
                            TrackRow(
                                track = track,
                                selected = index in state.selected,
                                onToggle = { viewModel.toggle(listOf(index)) },
                            )
                        }
                    }
                }
                if (!state.loading) {
                    Spacer(Modifier.height(Space.s3))
                    DiscogsLink(url = viewModel.discogsUrl)
                    Spacer(Modifier.height(Space.s4))
                }
            }

            ScrobbleBar(state = state, onScrobble = viewModel::scrobble)
        }

        ScrobbleOverlay(visible = state.showOverlay, count = state.overlayCount)
    }
}

@Composable
private fun TracklistAppBar(onBack: () -> Unit, onOpenSettings: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = VsBg.copy(alpha = 0.92f),
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VsIconButton(onClick = onBack, bordered = false, size = 46.dp, contentDescription = tr("Zurück", "Back")) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = VsFg, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            VsIconButton(onClick = onOpenSettings, bordered = false, size = 46.dp, contentDescription = "Einstellungen öffnen") {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = VsFg, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun TracksMissing(limitReached: Boolean, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = Space.s6),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (limitReached) {
                tr("Discogs braucht kurz Pause. Versuch es gleich noch einmal.", "Discogs needs a short break. Try again in a moment.")
            } else {
                tr("Keine Trackliste gefunden", "No tracklist found")
            },
            style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, color = VsFg),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Space.s4))
        VsButton(text = tr("Erneut versuchen", "Try again"), onClick = onRetry, fillMaxWidth = false)
    }
}

@Composable
private fun DiscogsLink(url: String) {
    val uriHandler = LocalUriHandler.current
    Surface(
        onClick = { uriHandler.openUri(url) },
        color = Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("↗", style = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = VsAccent))
            Text(
                text = tr("Platte auf Discogs ansehen", "View record on Discogs"),
                style = TextStyle(fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = VsAccent),
            )
        }
    }
}

@Composable
private fun SideHeader(side: Side, allSelected: Boolean, onToggle: () -> Unit) {
    val color = if (allSelected) VsAccent else VsMuted
    Surface(onClick = onToggle, color = Color.Transparent, shape = ShapeSm, modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp).height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val label = if (side.name == NO_SIDE) "TRACKLIST" else tr("SEITE ${side.name}", "SIDE ${side.name}")
            Text(label, style = TextStyle(fontFamily = VsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.24.em, color = color))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).height(1.dp).background(VsBorder))
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (allSelected) tr("✓ ${side.tracks.size} GEWÄHLT", "✓ ${side.tracks.size} SELECTED") else "${side.tracks.size} TRACKS",
                style = TextStyle(fontFamily = VsMono, fontSize = 10.sp, letterSpacing = 0.08.em, color = color),
            )
        }
    }
}

@Composable
private fun TrackRow(track: Track, selected: Boolean, onToggle: () -> Unit) {
    Surface(
        onClick = onToggle,
        color = if (selected) VsAccent.copy(alpha = 0.06f) else Color.Transparent,
        shape = ShapeSm,
        border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, VsAccent.copy(alpha = 0.20f)) else null,
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = if (selected) 9.dp else 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Box(Modifier.width(3.dp).height(28.dp).background(VsAccent, RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(11.dp))
            }
            Text(
                text = track.position,
                style = TextStyle(fontFamily = VsMono, fontSize = 11.5.sp, color = if (selected) VsAccent else VsMuted),
                modifier = Modifier.width(26.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = TextStyle(fontFamily = Inter, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = (-0.01).em, color = VsFg),
                )
                if (track.artist != null) {
                    Text(
                        text = track.artist,
                        style = TextStyle(fontFamily = Inter, fontSize = 12.sp, lineHeight = 16.sp, color = VsMuted),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(if (selected) VsAccent else VsSurface, CircleShape)
                    .border(2.dp, if (selected) VsAccent else VsBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ScrobbleBar(state: TracklistUiState, onScrobble: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = VsSurface.copy(alpha = 0.92f),
    ) {
        Row(
            modifier = Modifier.padding(start = Space.s4, end = Space.s4, top = 12.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (state.selectedCount > 0) tr("${state.selectedCount} von ${state.totalTracks} ausgewählt", "${state.selectedCount} of ${state.totalTracks} selected") else tr("Nichts ausgewählt", "Nothing selected"),
                    style = TextStyle(fontFamily = Inter, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em, color = VsFg),
                )
                Spacer(Modifier.height(3.dp))
                val subText: String
                val subColor: Color
                val error = state.error
                when {
                    error != null -> { subText = error.uppercase(); subColor = VsDanger }
                    state.lastScrobbled -> { subText = tr("● ZULETZT GESCROBBELT · GERADE EBEN", "● JUST SCROBBLED · JUST NOW"); subColor = VsSuccess }
                    state.selectedCount > 0 -> { subText = tr("SCROBBLE BEREIT", "READY TO SCROBBLE"); subColor = VsMuted }
                    else -> { subText = tr("TRACKS ANTIPPEN ZUM AUSWÄHLEN", "TAP TRACKS TO SELECT"); subColor = VsMuted }
                }
                Text(
                    subText,
                    style = TextStyle(fontFamily = VsMono, fontSize = 10.sp, letterSpacing = 0.08.em, color = subColor),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(14.dp))
            ScrobbleButton(count = state.selectedCount, busy = state.busy, onClick = onScrobble)
        }
    }
}

@Composable
private fun ScrobbleButton(count: Int, busy: Boolean, onClick: () -> Unit) {
    val enabled = count > 0 && !busy
    val label = when {
        busy -> tr("Scrobble …", "Scrobble …")
        count == 0 -> tr("Tracks auswählen", "Select tracks")
        count == 1 -> tr("1 Track scrobbeln", "Scrobble 1 track")
        else -> tr("$count Tracks scrobbeln", "Scrobble $count tracks")
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) VsAccent else VsBorder,
        contentColor = if (enabled) VsAccentOn else VsMuted,
        modifier = Modifier.height(54.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (busy) {
                VsSpinner(size = 15.dp, color = Color.White)
                Spacer(Modifier.width(10.dp))
            }
            Text(label, style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em))
        }
    }
}

@Composable
private fun ScrobbleOverlay(visible: Boolean, count: Int) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(vsTween(Motion.Base)),
        exit = fadeOut(vsTween(Motion.Base)),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp),
                shape = RoundedCornerShape(24.dp),
                color = VsSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, VsBorder),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(72.dp).background(VsSuccess, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedCheck(play = visible, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = tr("Gescrobbelt!", "Scrobbled!"),
                        style = TextStyle(fontFamily = Inter, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.03).em, color = VsFg),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr("${count} ${if (count == 1) "TRACK" else "TRACKS"} AN LAST.FM GESENDET", "${count} ${if (count == 1) "TRACK" else "TRACKS"} SENT TO LAST.FM"),
                        style = TextStyle(fontFamily = VsMono, fontSize = 11.sp, letterSpacing = 0.1.em, color = VsMuted),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
