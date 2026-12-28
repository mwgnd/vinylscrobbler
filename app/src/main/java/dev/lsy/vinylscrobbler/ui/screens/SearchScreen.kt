package dev.lsy.vinylscrobbler.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lsy.vinylscrobbler.appLocator
import dev.lsy.vinylscrobbler.data.repository.SearchFailure
import dev.lsy.vinylscrobbler.domain.model.SearchHit
import dev.lsy.vinylscrobbler.i18n.tr
import dev.lsy.vinylscrobbler.ui.components.CenteredMessage
import dev.lsy.vinylscrobbler.ui.components.NoRecordsFound
import dev.lsy.vinylscrobbler.ui.components.RecordGrid
import dev.lsy.vinylscrobbler.ui.components.RecordGridSkeleton
import dev.lsy.vinylscrobbler.ui.components.RecordInfoLine
import dev.lsy.vinylscrobbler.ui.components.RecordSearchField
import dev.lsy.vinylscrobbler.ui.components.RecordTile
import dev.lsy.vinylscrobbler.ui.components.VinylDisc
import dev.lsy.vinylscrobbler.ui.components.VsButton
import dev.lsy.vinylscrobbler.ui.components.VsIconButton
import dev.lsy.vinylscrobbler.ui.components.VsWordmark
import dev.lsy.vinylscrobbler.ui.theme.Space
import dev.lsy.vinylscrobbler.ui.theme.VsBg
import dev.lsy.vinylscrobbler.ui.vsViewModel

/** The home screen of everyone using the app without a Discogs account: look a record up, open it. */
@Composable
fun SearchScreen(
    onOpenHit: (SearchHit) -> Unit,
    onOpenSettings: () -> Unit,
    onDiscogsConnected: () -> Unit,
    viewModel: SearchViewModel = vsViewModel { locator, _ -> SearchViewModel(locator.searchRepository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Connecting Discogs in the settings brings a collection, which then is the better home.
    val discogs by LocalContext.current.appLocator.settingsRepository.discogsAccount
        .collectAsStateWithLifecycle(initialValue = null)
    val discogsConnected = discogs != null
    LaunchedEffect(discogsConnected) {
        if (discogsConnected) onDiscogsConnected()
    }

    // Above the keyboard, which would otherwise cover the last row and the button below it.
    Column(Modifier.fillMaxSize().imePadding()) {
        SearchTopBlock(query = state.query, onQueryChange = viewModel::setQuery, onOpenSettings = onOpenSettings)

        when (val phase = state.phase) {
            SearchPhase.Idle -> CenteredMessage(
                text = tr("Welche Platte liegt auf?", "What's on the turntable?"),
                picture = { VinylDisc(modifier = Modifier.size(116.dp)) },
            )

            SearchPhase.Loading -> {
                Spacer(Modifier.height(Space.s3))
                RecordGridSkeleton()
            }

            is SearchPhase.Failed -> CenteredMessage(
                text = when (phase.failure) {
                    SearchFailure.RATE_LIMIT -> tr("Gerade kommen zu viele Anfragen bei Discogs an. Versuch es in einer Minute noch einmal.", "Discogs is getting too many requests right now. Try again in a minute.")
                    SearchFailure.OTHER -> tr("Suche fehlgeschlagen. Prüfe deine Verbindung.", "Search failed. Check your connection.")
                },
                action = tr("Erneut versuchen", "Try again"),
                onAction = viewModel::retry,
            )

            SearchPhase.Results ->
                if (state.hits.isEmpty()) {
                    NoRecordsFound(query = state.query.trim(), onSuggestion = viewModel::setQuery)
                } else {
                    Results(state = state, onOpenHit = onOpenHit, onLoadMore = viewModel::loadMore)
                }
        }
    }
}

@Composable
private fun SearchTopBlock(query: String, onQueryChange: (String) -> Unit, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VsBg.copy(alpha = 0.92f))
            .padding(start = Space.s4, end = Space.s4, top = 14.dp, bottom = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VsWordmark(nameSize = 18.dp)
            Spacer(Modifier.weight(1f))
            VsIconButton(onClick = onOpenSettings, contentDescription = tr("Einstellungen öffnen", "Open settings")) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        RecordSearchField(query = query, onQueryChange = onQueryChange)
    }
}

@Composable
private fun Results(state: SearchUiState, onOpenHit: (SearchHit) -> Unit, onLoadMore: () -> Unit) {
    val count = state.hits.size
    RecordInfoLine(
        count = if (count == 1) tr("1 TREFFER", "1 RESULT") else tr("$count TREFFER", "$count RESULTS"),
        source = "DISCOGS",
    )
    RecordGrid {
        items(state.hits, key = { it.key }) { hit ->
            RecordTile(hit.title, hit.artist, hit.coverUrl, coverStyle = 0, onClick = { onOpenHit(hit) })
        }
        if (state.more != MoreState.HIDDEN) {
            item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                VsButton(
                    text = if (state.more == MoreState.FAILED) {
                        tr("Erneut versuchen", "Try again")
                    } else {
                        tr("Platte nicht dabei? Weitere suchen", "Not your record? Search more")
                    },
                    onClick = onLoadMore,
                    loading = state.more == MoreState.LOADING,
                )
            }
        }
    }
}
