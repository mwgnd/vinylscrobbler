package dev.lsy.vinylscrobbler.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lsy.vinylscrobbler.data.repository.ScrobbleRepository
import dev.lsy.vinylscrobbler.data.repository.SearchException
import dev.lsy.vinylscrobbler.data.repository.SearchFailure
import dev.lsy.vinylscrobbler.data.repository.SettingsRepository
import dev.lsy.vinylscrobbler.data.repository.TracklistSource
import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.domain.model.Track
import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.i18n.pick
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TracklistUiState(
    val record: Record? = null,
    val loading: Boolean = true,
    /** Loading failed because Discogs takes no more requests for the moment. */
    val limitReached: Boolean = false,
    /** Indices into [Record.allTracks]. Positions will not do: parts of a medley can share one. */
    val selected: Set<Int> = emptySet(),
    val busy: Boolean = false,
    val showOverlay: Boolean = false,
    val overlayCount: Int = 0,
    /** The overlay must not claim that Last.fm got anything. */
    val overlayDemo: Boolean = false,
    val lastScrobbled: Boolean = false,
    val error: String? = null,
) {
    val totalTracks: Int get() = record?.trackCount ?: 0
    val selectedCount: Int get() = selected.size
    val allSelected: Boolean get() = totalTracks > 0 && selectedCount == totalTracks
    val tracksMissing: Boolean get() = !loading && totalTracks == 0
    val selectedTracks: List<Track> get() = record?.allTracks.orEmpty().filterIndexed { index, _ -> index in selected }

    /** Selects all of [tracks], or clears them when they already are. */
    fun toggled(tracks: Iterable<Int>): TracklistUiState = copy(
        selected = if (tracks.all { it in selected }) selected - tracks.toSet() else selected + tracks,
        lastScrobbled = false,
        error = null,
    )
}

class TracklistViewModel(
    private val source: TracklistSource,
    private val scrobbler: ScrobbleRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val discogsUrl: String get() = source.discogsUrl

    private val _state = MutableStateFlow(TracklistUiState())
    val state: StateFlow<TracklistUiState> = _state.asStateFlow()

    /** Emits when the open record vanishes from the cache, so the screen can leave. */
    private val _recordGone = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val recordGone: SharedFlow<Unit> = _recordGone.asSharedFlow()

    private var overlayEnabled: Boolean = true
    private var lang: Lang = Lang.DE

    init {
        viewModelScope.launch {
            settings.showOverlay.collect { overlayEnabled = it }
        }
        viewModelScope.launch {
            settings.language.collect { lang = it }
        }
        viewModelScope.launch {
            // Leaving the demo wipes the sample records; a tracklist left open on one of them
            // would otherwise still offer to scrobble tracks that no longer exist — to a real
            // Last.fm account, now that connecting is what ended the demo.
            source.available.collect { available ->
                if (!available && _state.value.record != null) _recordGone.emit(Unit)
            }
        }
        load()
    }

    fun retry() {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true) }
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val result = source.load()
            val preselect = settings.preselectAll.first()
            _state.update {
                val record = result.getOrNull() ?: it.record
                it.copy(
                    record = record,
                    loading = false,
                    limitReached = (result.exceptionOrNull() as? SearchException)?.failure == SearchFailure.RATE_LIMIT,
                    selected = if (preselect) record?.allTracks.orEmpty().indices.toSet() else emptySet(),
                )
            }
        }
    }

    fun toggle(tracks: Iterable<Int>) = _state.update { it.toggled(tracks) }

    fun toggleAll() = _state.update { it.toggled(it.record?.allTracks.orEmpty().indices) }

    fun scrobble() {
        val current = _state.value
        val record = current.record ?: return
        if (current.busy || current.selected.isEmpty()) return
        val tracks = current.selectedTracks
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            // Last line of defence against scrobbling a record that was deleted under us.
            if (!source.available.first()) {
                _state.update { it.copy(busy = false) }
                _recordGone.emit(Unit)
                return@launch
            }
            val demo = scrobbler.isDemo()
            val result = scrobbler.scrobble(record.artist, record.title, tracks)
            val accepted = result.getOrNull()
            if (accepted == null || accepted <= 0) {
                _state.update {
                    it.copy(
                        busy = false,
                        error = result.exceptionOrNull()?.message
                            ?: pick(lang, "Last.fm hat den Scrobble abgelehnt.", "Last.fm rejected the scrobble."),
                    )
                }
                return@launch
            }
            if (overlayEnabled) {
                _state.update { it.copy(busy = false, showOverlay = true, overlayCount = accepted, overlayDemo = demo) }
                delay(2000)
                _state.update { it.copy(showOverlay = false, selected = emptySet(), lastScrobbled = true) }
            } else {
                _state.update { it.copy(busy = false, selected = emptySet(), lastScrobbled = true) }
            }
        }
    }
}
