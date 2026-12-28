package dev.lsy.vinylscrobbler.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.components.CenteredMessage
import dev.lsy.vinylscrobbler.ui.components.CountChip
import dev.lsy.vinylscrobbler.ui.components.NoRecordsFound
import dev.lsy.vinylscrobbler.ui.components.PillTone
import dev.lsy.vinylscrobbler.ui.components.RecordGrid
import dev.lsy.vinylscrobbler.ui.components.RecordGridSkeleton
import dev.lsy.vinylscrobbler.ui.components.RecordInfoLine
import dev.lsy.vinylscrobbler.ui.components.RecordSearchField
import dev.lsy.vinylscrobbler.ui.components.RecordTile
import dev.lsy.vinylscrobbler.ui.components.StatePill
import dev.lsy.vinylscrobbler.ui.components.VsIconButton
import dev.lsy.vinylscrobbler.ui.components.VsWordmark
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsBg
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

    // Above the keyboard, which would otherwise cover the last rows.
    Column(Modifier.fillMaxSize().imePadding()) {
        CollectionTopBlock(
            totalCount = state.totalCount,
            demoMode = state.demoMode,
            query = state.query,
            refreshing = state.refreshing,
            onQueryChange = viewModel::setQuery,
            onRefresh = viewModel::refresh,
            onOpenSettings = onOpenSettings,
        )

        val count = state.filtered.size
        RecordInfoLine(
            count = if (count == 1) tr("1 PLATTE", "1 RECORD") else tr("$count PLATTEN", "$count RECORDS"),
            source = tr("DISCOGS-SYNC", "DISCOGS SYNC"),
        )

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when (state.content) {
                CollectionContent.LOADING -> RecordGridSkeleton()
                CollectionContent.SYNC_FAILED -> CenteredMessage(
                    text = tr("Sammlung konnte nicht geladen werden. Prüfe deine Verbindung.", "Couldn't load your collection. Check your connection."),
                    action = tr("Erneut versuchen", "Try again"),
                    onAction = viewModel::refresh,
                )
                CollectionContent.EMPTY -> CenteredMessage(
                    text = tr("Deine Discogs-Sammlung ist noch leer", "Your Discogs collection is still empty"),
                    action = tr("Neu laden", "Reload"),
                    onAction = viewModel::refresh,
                )
                CollectionContent.NO_MATCH -> NoRecordsFound(query = state.query, onSuggestion = viewModel::setQuery)
                CollectionContent.RECORDS -> RecordGrid {
                    items(state.filtered, key = { it.id }) { record ->
                        RecordTile(record.title, record.artist, record.coverUrl, record.coverStyle, onClick = { onOpenRecord(record.id) })
                    }
                }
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
        RecordSearchField(query = query, onQueryChange = onQueryChange)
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
