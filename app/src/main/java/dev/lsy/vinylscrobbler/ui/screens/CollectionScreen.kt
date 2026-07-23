package dev.lsy.vinylscrobbler.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.components.CoverArt
import dev.lsy.vinylscrobbler.ui.components.CountChip
import dev.lsy.vinylscrobbler.ui.components.PillTone
import dev.lsy.vinylscrobbler.ui.components.StatePill
import dev.lsy.vinylscrobbler.ui.components.ShimmerTile
import dev.lsy.vinylscrobbler.ui.components.VsIconButton
import dev.lsy.vinylscrobbler.ui.components.VsWordmark
import dev.lsy.vinylscrobbler.ui.theme.Inter
import dev.lsy.vinylscrobbler.ui.theme.ShapePill
import dev.lsy.vinylscrobbler.ui.theme.ShapeSm
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsAccent
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.theme.VsBorder
import dev.lsy.vinylscrobbler.ui.theme.VsFg
import dev.lsy.vinylscrobbler.ui.theme.VsMono
import dev.lsy.vinylscrobbler.ui.theme.VsMuted
import dev.lsy.vinylscrobbler.ui.theme.VsSurface
import dev.lsy.vinylscrobbler.ui.theme.VsSurfaceWarm
import dev.lsy.vinylscrobbler.ui.vsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
    onOpenRecord: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: CollectionViewModel = vsViewModel { locator, _ ->
        CollectionViewModel(locator.collectionRepository, locator.settingsRepository)
    },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        CollectionTopBlock(
            totalCount = state.totalCount,
            demoMode = state.demoMode,
            query = state.query,
            refreshing = state.refreshing,
            onQueryChange = viewModel::setQuery,
            onRefresh = viewModel::refresh,
            onOpenSettings = onOpenSettings,
        )

        ResultLine(count = state.filtered.size)

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.refreshing -> SkeletonGrid()
                state.filtered.isEmpty() -> EmptyState(query = state.query, onSuggestion = viewModel::setQuery)
                else -> RecordGrid(records = state.filtered, onOpenRecord = onOpenRecord)
            }
        }
    }
}

@Composable
private fun CollectionTopBlock(
    totalCount: Int,
    demoMode: Boolean,
    query: String,
    refreshing: Boolean,
    onQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VsBg.copy(alpha = 0.92f))
            .padding(start = Space.s4, end = Space.s4, top = 14.dp, bottom = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VsWordmark(nameSize = 18.dp)
            Spacer(Modifier.width(10.dp))
            // Only ever one chip here: wordmark + two chips + both buttons overflow the bar on a
            // 1080px screen. The record count is repeated in the result line below anyway.
            if (demoMode) {
                StatePill(tr("DEMO", "DEMO"), PillTone.Neutral)
            } else {
                CountChip(if (totalCount == 1) tr("1 Platte", "1 record") else tr("$totalCount Platten", "$totalCount records"))
            }
            Spacer(Modifier.weight(1f))
            RefreshButton(refreshing = refreshing, onRefresh = onRefresh)
            Spacer(Modifier.width(Space.s2))
            VsIconButton(onClick = onOpenSettings, contentDescription = "Einstellungen öffnen") {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        SearchBar(query = query, onQueryChange = onQueryChange)
    }
}

@Composable
private fun RefreshButton(refreshing: Boolean, onRefresh: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "refresh")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(800, easing = LinearEasing)),
        label = "refresh-angle",
    )
    VsIconButton(onClick = onRefresh, contentDescription = "Sammlung neu laden") {
        Icon(
            Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(19.dp).then(if (refreshing) Modifier.rotate(angle) else Modifier),
        )
    }
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = ShapePill,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (query.isNotEmpty()) VsAccent else VsBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = Space.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = VsMuted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = tr("Album oder Künstler suchen …", "Search album or artist …"),
                        style = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = VsMuted),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = VsFg),
                    cursorBrush = SolidColor(VsAccent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(Space.s2))
                Surface(
                    onClick = { onQueryChange("") },
                    shape = CircleShape,
                    color = VsSurfaceWarm,
                    modifier = Modifier.size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Suche leeren", tint = VsFg, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultLine(count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (count == 1) tr("1 PLATTE", "1 RECORD") else tr("$count PLATTEN", "$count RECORDS"),
            style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, color = VsMuted),
        )
        Text(tr("DISCOGS-SYNC", "DISCOGS SYNC"), style = TextStyle(fontFamily = VsMono, fontSize = 10.5.sp, color = VsMuted))
    }
}

@Composable
private fun RecordGrid(records: List<Record>, onOpenRecord: (Long) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = Space.s6),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(records, key = { it.id }) { record ->
            RecordTile(record = record, onClick = { onOpenRecord(record.id) })
        }
    }
}

@Composable
private fun RecordTile(record: Record, onClick: () -> Unit) {
    Surface(onClick = onClick, color = androidx.compose.ui.graphics.Color.Transparent) {
        Column {
            CoverArt(
                coverUrl = record.coverUrl,
                coverStyle = record.coverStyle,
                title = record.title,
                artist = record.artist,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(ShapeSm),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = record.title,
                style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp, letterSpacing = (-0.01).em, color = VsFg),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = record.artist,
                style = TextStyle(fontFamily = Inter, fontSize = 11.sp, lineHeight = 14.sp, color = VsMuted),
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun SkeletonGrid() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Space.s4),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ShimmerTile(Modifier.weight(1f).aspectRatio(1f))
                ShimmerTile(Modifier.weight(1f).aspectRatio(1f))
            }
        }
    }
}

@Composable
private fun EmptyState(query: String, onSuggestion: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Space.s5),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(74.dp)
                .border(2.dp, VsBorder, CircleShape)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = VsMuted, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = tr("Keine Platte für „$query“", "No record for “$query”"),
            style = TextStyle(fontFamily = Inter, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, color = VsFg),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr("Prüfe die Schreibweise oder such nach einem Künstler.", "Check the spelling or search for an artist."),
            style = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = VsMuted),
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
            listOf("Miles", "Daft Punk", "Joy Division").forEach { suggestion ->
                SuggestionChip(label = suggestion, onClick = { onSuggestion(suggestion) })
            }
        }
    }
}

@Composable
private fun SuggestionChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ShapePill,
        color = VsSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, VsBorder),
    ) {
        Text(
            text = tr("„$label“", "“$label”"),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = TextStyle(fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = VsFg),
        )
    }
}
