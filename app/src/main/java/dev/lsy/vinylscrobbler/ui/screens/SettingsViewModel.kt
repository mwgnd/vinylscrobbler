package dev.lsy.vinylscrobbler.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lsy.vinylscrobbler.ThemeMode
import dev.lsy.vinylscrobbler.data.repository.AccountsRepository
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.data.repository.ScrobbleRepository
import dev.lsy.vinylscrobbler.data.repository.SettingsRepository
import dev.lsy.vinylscrobbler.domain.model.DiscogsAccount
import dev.lsy.vinylscrobbler.domain.model.LastFmAccount
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SettingsUiState(
    val discogs: DiscogsAccount? = null,
    val lastFm: LastFmAccount? = null,
    val preselectAll: Boolean = false,
    val showOverlay: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastSyncMillis: Long = 0L,
    val cacheBytes: Long = 0L,
    val connectingDiscogs: Boolean = false,
    val connectingLastFm: Boolean = false,
    val resyncingDiscogs: Boolean = false,
    val clearingCache: Boolean = false,
    val wipeArmed: Boolean = false,
    val wipedNote: String? = null,
    val scrobbleCount: Int = 0,
)

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val accounts: AccountsRepository,
    private val collection: CollectionRepository,
    private val scrobbleRepository: ScrobbleRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state

    private var disarmJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                settings.discogsAccount,
                settings.lastFmAccount,
                settings.preselectAll,
                settings.showOverlay,
                settings.lastSyncMillis,
            ) { discogs, lastFm, preselect, overlay, lastSync ->
                SettingsSnapshot(discogs, lastFm, preselect, overlay, lastSync)
            }.collect { snap ->
                _state.update {
                    it.copy(
                        discogs = snap.discogs,
                        lastFm = snap.lastFm,
                        preselectAll = snap.preselect,
                        showOverlay = snap.overlay,
                        lastSyncMillis = snap.lastSync,
                    )
                }
            }
        }
        viewModelScope.launch {
            scrobbleRepository.observeCount().collect { count ->
                _state.update { it.copy(scrobbleCount = count) }
            }
        }
        viewModelScope.launch {
            settings.themeMode.collect { mode ->
                _state.update { it.copy(themeMode = mode) }
            }
        }
        refreshCacheSize()
    }

    private fun refreshCacheSize() {
        viewModelScope.launch {
            _state.update { it.copy(cacheBytes = settings.cacheSizeBytes()) }
        }
    }

    fun togglePreselectAll() {
        viewModelScope.launch { settings.setPreselectAll(!_state.value.preselectAll) }
    }

    fun toggleShowOverlay() {
        viewModelScope.launch { settings.setShowOverlay(!_state.value.showOverlay) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun connectDiscogs() {
        if (_state.value.connectingDiscogs || _state.value.discogs != null) return
        _state.update { it.copy(connectingDiscogs = true) }
        viewModelScope.launch {
            accounts.connectDiscogs()
            _state.update { it.copy(connectingDiscogs = false) }
        }
    }

    fun connectLastFm() {
        if (_state.value.connectingLastFm || _state.value.lastFm != null) return
        _state.update { it.copy(connectingLastFm = true) }
        viewModelScope.launch {
            accounts.connectLastFm()
            _state.update { it.copy(connectingLastFm = false) }
        }
    }

    fun disconnectDiscogs() {
        viewModelScope.launch { accounts.disconnectDiscogs() }
    }

    fun disconnectLastFm() {
        viewModelScope.launch { accounts.disconnectLastFm() }
    }

    fun resyncDiscogs() {
        if (_state.value.resyncingDiscogs) return
        _state.update { it.copy(resyncingDiscogs = true) }
        viewModelScope.launch {
            collection.refresh()
            delay(600)
            _state.update { it.copy(resyncingDiscogs = false) }
        }
    }

    fun clearCache() {
        if (_state.value.clearingCache) return
        _state.update { it.copy(clearingCache = true) }
        viewModelScope.launch {
            settings.clearCache()
            delay(500)
            _state.update { it.copy(clearingCache = false, cacheBytes = settings.cacheSizeBytes()) }
        }
    }

    fun onWipeTap() {
        if (!_state.value.wipeArmed) {
            _state.update { it.copy(wipeArmed = true, wipedNote = null) }
            disarmJob?.cancel()
            disarmJob = viewModelScope.launch {
                delay(3000)
                _state.update { it.copy(wipeArmed = false) }
            }
            return
        }
        disarmJob?.cancel()
        viewModelScope.launch {
            settings.resetAll()
            settings.clearCache()
            scrobbleRepository.clearHistory()
            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            _state.update { it.copy(wipeArmed = false, cacheBytes = 0L, wipedNote = "ZURÜCKGESETZT · $time") }
        }
    }

    private data class SettingsSnapshot(
        val discogs: DiscogsAccount?,
        val lastFm: LastFmAccount?,
        val preselect: Boolean,
        val overlay: Boolean,
        val lastSync: Long,
    )
}
