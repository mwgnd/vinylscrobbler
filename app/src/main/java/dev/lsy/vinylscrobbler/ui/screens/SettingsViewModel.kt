package dev.lsy.vinylscrobbler.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lsy.vinylscrobbler.ThemeMode
import dev.lsy.vinylscrobbler.data.auth.AuthCoordinator
import dev.lsy.vinylscrobbler.data.auth.AuthStart
import dev.lsy.vinylscrobbler.data.repository.AccountsRepository
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.data.repository.ScrobbleRepository
import dev.lsy.vinylscrobbler.data.repository.SettingsRepository
import dev.lsy.vinylscrobbler.domain.model.DiscogsAccount
import dev.lsy.vinylscrobbler.domain.model.LastFmAccount
import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import dev.lsy.vinylscrobbler.i18n.pick
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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
    /** Null when this build counts nothing. */
    val anonymousStats: Boolean? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languagePref: LanguagePref = LanguagePref.SYSTEM,
    val lastSyncMillis: Long = 0L,
    val cacheBytes: Long = 0L,
    val connectingDiscogs: Boolean = false,
    val connectingLastFm: Boolean = false,
    val resyncingDiscogs: Boolean = false,
    val clearingCache: Boolean = false,
    val wipeArmed: Boolean = false,
    val wipedNote: String? = null,
    val scrobbleCount: Int = 0,
    val accountError: String? = null,
    val demoMode: Boolean = false,
)

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val accounts: AccountsRepository,
    private val collection: CollectionRepository,
    private val scrobbleRepository: ScrobbleRepository,
    private val coordinator: AuthCoordinator,
    private val hasStats: Boolean = false,
) : ViewModel() {

    private val openUrl = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openUrlEvents: SharedFlow<String> = openUrl.asSharedFlow()

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val _wiped = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val wiped: SharedFlow<Unit> = _wiped.asSharedFlow()

    private val lang = MutableStateFlow(Lang.DE)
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
                        // An account arriving ends the handshake it belongs to.
                        connectingDiscogs = it.connectingDiscogs && snap.discogs == null,
                        connectingLastFm = it.connectingLastFm && snap.lastFm == null,
                        accountError = if (snap.discogs != null || snap.lastFm != null) null else it.accountError,
                    )
                }
            }
        }
        viewModelScope.launch {
            coordinator.discogsError.collect { message ->
                _state.update { it.copy(connectingDiscogs = false, accountError = message) }
            }
        }
        viewModelScope.launch {
            coordinator.lastFmError.collect { message ->
                _state.update { it.copy(connectingLastFm = false, accountError = message) }
            }
        }
        viewModelScope.launch {
            scrobbleRepository.observeCount().collect { count ->
                _state.update { it.copy(scrobbleCount = count) }
            }
        }
        if (hasStats) {
            viewModelScope.launch {
                settings.anonymousStats.collect { on -> _state.update { it.copy(anonymousStats = on) } }
            }
        }
        viewModelScope.launch {
            settings.themeMode.collect { mode ->
                _state.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            settings.languagePref.collect { pref ->
                _state.update { it.copy(languagePref = pref) }
            }
        }
        viewModelScope.launch {
            settings.language.collect { resolved -> lang.value = resolved }
        }
        viewModelScope.launch {
            settings.demoMode.collect { demo -> _state.update { it.copy(demoMode = demo) } }
        }
        viewModelScope.launch {
            // Reflect a handshake still pending from an earlier visit, and keep the Last.fm
            // poll alive after the user comes back from the browser.
            if (coordinator.hasPendingDiscogs()) {
                _state.update { it.copy(connectingDiscogs = it.discogs == null) }
            }
            val lastFmToken = coordinator.pendingLastFmToken()
            if (lastFmToken != null) {
                _state.update { it.copy(connectingLastFm = it.lastFm == null) }
                coordinator.resumeLastFmPoll(lastFmToken)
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

    fun toggleAnonymousStats() {
        val on = _state.value.anonymousStats ?: return
        viewModelScope.launch { settings.setAnonymousStats(!on) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setLanguagePref(pref: LanguagePref) {
        viewModelScope.launch { settings.setLanguagePref(pref) }
    }

    // Both go through the AuthCoordinator, same as the onboarding Connect screen. Calling
    // AccountsRepository directly skips the OAuth handshake entirely, so reconnecting from here
    // could only ever fail once the stored tokens were gone.
    fun connectDiscogs() {
        if (_state.value.connectingDiscogs || _state.value.discogs != null) return
        _state.update { it.copy(connectingDiscogs = true) }
        viewModelScope.launch {
            when (val result = coordinator.startDiscogs()) {
                is AuthStart.OpenBrowser -> openUrl.emit(result.url)
                is AuthStart.Failed -> {
                    _state.update { it.copy(connectingDiscogs = false, accountError = result.message) }
                    return@launch
                }
                AuthStart.CompletedInline -> _state.update { it.copy(connectingDiscogs = false) }
            }
            exitDemo()
        }
    }

    fun connectLastFm() {
        if (_state.value.connectingLastFm || _state.value.lastFm != null) return
        _state.update { it.copy(connectingLastFm = true) }
        viewModelScope.launch {
            when (val result = coordinator.startLastFm()) {
                is AuthStart.OpenBrowser -> openUrl.emit(result.url)
                is AuthStart.Failed -> {
                    _state.update { it.copy(connectingLastFm = false, accountError = result.message) }
                    return@launch
                }
                AuthStart.CompletedInline -> _state.update { it.copy(connectingLastFm = false) }
            }
            exitDemo()
        }
    }

    /**
     * Leaves the demo and drops everything it produced, so sample records and sample scrobbles
     * can never mix with a real account. No-op outside the demo.
     */
    private suspend fun leaveDemo() {
        if (!_state.value.demoMode) return
        settings.setDemoMode(false)
        collection.clear()
        scrobbleRepository.clearHistory()
    }

    /**
     * Leaves the demo for the connect screen, on request or because a real sign-in is under way.
     * Going back to the collection would be a dead end, it is empty now. The connect screen follows
     * the pending sign-in and offers what is still missing.
     */
    fun exitDemo() {
        if (!_state.value.demoMode) return
        viewModelScope.launch {
            leaveDemo()
            _wiped.emit(Unit)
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
            _state.update {
                it.copy(
                    wipeArmed = false,
                    cacheBytes = 0L,
                    wipedNote = pick(lang.value, "ZURÜCKGESETZT · $time", "RESET · $time"),
                )
            }
            _wiped.emit(Unit)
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
