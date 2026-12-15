package dev.lsy.vinylscrobbler.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.data.repository.ScrobbleRepository
import dev.lsy.vinylscrobbler.data.repository.SettingsRepository
import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.domain.model.Side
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
    val selected: Set<String> = emptySet(),
    val busy: Boolean = false,
    val showOverlay: Boolean = false,
    val overlayCount: Int = 0,
    val lastScrobbled: Boolean = false,
    val error: String? = null,
) {
    val totalTracks: Int get() = record?.trackCount ?: 0
    val selectedCount: Int get() = selected.size
    val allSelected: Boolean get() = totalTracks > 0 && selectedCount == totalTracks
}

class TracklistViewModel(
    private val recordId: Long,
    private val collection: CollectionRepository,
    private val scrobbler: ScrobbleRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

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
            collection.observeRecordExists(recordId).collect { exists ->
                if (!exists && _state.value.record != null) _recordGone.emit(Unit)
            }
        }
        viewModelScope.launch {
            val record = collection.getRecord(recordId) ?: return@launch
            val preselect = settings.preselectAll.first()
            _state.update {
                it.copy(
                    record = record,
                    selected = if (preselect) record.allTracks.map { t -> t.position }.toSet() else emptySet(),
                )
            }
        }
    }

    fun toggleTrack(position: String) {
        _state.update { s ->
            val next = s.selected.toMutableSet()
            if (!next.add(position)) next.remove(position)
            s.copy(selected = next, lastScrobbled = false, error = null)
        }
    }

    fun toggleSide(side: Side) {
        _state.update { s ->
            val next = s.selected.toMutableSet()
            val positions = side.tracks.map { it.position }
            if (positions.all { it in next }) positions.forEach { next.remove(it) } else positions.forEach { next.add(it) }
            s.copy(selected = next, lastScrobbled = false, error = null)
        }
    }

    fun toggleAll() {
        _state.update { s ->
            val record = s.record ?: return@update s
            val all = record.allTracks.map { it.position }
            val next = if (s.selected.size == all.size) emptySet() else all.toSet()
            s.copy(selected = next, lastScrobbled = false, error = null)
        }
    }

    fun scrobble() {
        val current = _state.value
        val record = current.record ?: return
        if (current.busy || current.selected.isEmpty()) return
        val tracks = record.allTracks.filter { it.position in current.selected }
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            // Last line of defence against scrobbling a record that was deleted under us.
            if (collection.getRecord(recordId) == null) {
                _state.update { it.copy(busy = false) }
                _recordGone.emit(Unit)
                return@launch
            }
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
                _state.update { it.copy(busy = false, showOverlay = true, overlayCount = accepted) }
                delay(2000)
                _state.update { it.copy(showOverlay = false, selected = emptySet(), lastScrobbled = true) }
            } else {
                _state.update { it.copy(busy = false, selected = emptySet(), lastScrobbled = true) }
            }
        }
    }
}
