package dev.lsy.vinylscrobbler.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lsy.vinylscrobbler.data.auth.AuthCoordinator
import dev.lsy.vinylscrobbler.data.auth.AuthStart
import dev.lsy.vinylscrobbler.data.repository.AccountsRepository
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.data.repository.SettingsRepository
import dev.lsy.vinylscrobbler.domain.model.DiscogsAccount
import dev.lsy.vinylscrobbler.domain.model.LastFmAccount
import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import dev.lsy.vinylscrobbler.i18n.pick
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AccountUiState {
    data object Disconnected : AccountUiState
    data object Connecting : AccountUiState
    data class Connected(val title: String, val meta: String) : AccountUiState
    data class Error(val message: String) : AccountUiState
}

data class ConnectUiState(
    val discogs: AccountUiState = AccountUiState.Disconnected,
    val lastFm: AccountUiState = AccountUiState.Disconnected,
    val syncingCollection: Boolean = false,
    val languagePref: LanguagePref = LanguagePref.SYSTEM,
) {
    val bothConnected: Boolean
        get() = discogs is AccountUiState.Connected && lastFm is AccountUiState.Connected
}

class ConnectViewModel(
    private val accounts: AccountsRepository,
    private val collection: CollectionRepository,
    private val coordinator: AuthCoordinator,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val discogsTransient = MutableStateFlow<AccountUiState>(AccountUiState.Disconnected)
    private val lastFmTransient = MutableStateFlow<AccountUiState>(AccountUiState.Disconnected)
    private val syncing = MutableStateFlow(false)
    private val lang = MutableStateFlow(Lang.DE)

    private val openUrl = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openUrlEvents = openUrl.asSharedFlow()

    private var lastFmAttempts = 0

    // The resolved language is part of the combine (not read out of band from `lang`), so the
    // connected labels can never render one emission behind a language switch.
    val state: StateFlow<ConnectUiState> = combine(
        combine(accounts.discogsAccount, discogsTransient, settings.language) { account, transient, lang ->
            if (account != null) connectedDiscogs(account, lang) else transient
        },
        combine(accounts.lastFmAccount, lastFmTransient, settings.language) { account, transient, lang ->
            if (account != null) connectedLastFm(account, lang) else transient
        },
        syncing,
        settings.languagePref,
    ) { discogs, lastFm, sync, pref ->
        ConnectUiState(discogs = discogs, lastFm = lastFm, syncingCollection = sync, languagePref = pref)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ConnectUiState())

    init {
        viewModelScope.launch {
            accounts.discogsAccount.collect { account ->
                if (account != null) discogsTransient.value = AccountUiState.Disconnected
            }
        }
        viewModelScope.launch {
            accounts.lastFmAccount.collect { account ->
                if (account != null) lastFmTransient.value = AccountUiState.Disconnected
            }
        }
        viewModelScope.launch {
            coordinator.discogsError.collect { message ->
                discogsTransient.value = AccountUiState.Error(message)
            }
        }
        viewModelScope.launch {
            coordinator.lastFmError.collect { message ->
                lastFmTransient.value = AccountUiState.Error(message)
            }
        }
        viewModelScope.launch {
            if (coordinator.hasPendingDiscogs() && state.value.discogs !is AccountUiState.Connected) {
                discogsTransient.value = AccountUiState.Connecting
            }
            val lastFmToken = coordinator.pendingLastFmToken()
            if (lastFmToken != null && state.value.lastFm !is AccountUiState.Connected) {
                lastFmTransient.value = AccountUiState.Connecting
                coordinator.resumeLastFmPoll(lastFmToken)
            }
        }
        viewModelScope.launch {
            settings.language.collect { resolved -> lang.value = resolved }
        }
    }

    fun setLanguagePref(pref: LanguagePref) {
        viewModelScope.launch { settings.setLanguagePref(pref) }
    }

    fun connectDiscogs() {
        val current = state.value.discogs
        if (current is AccountUiState.Connecting || current is AccountUiState.Connected) return
        discogsTransient.value = AccountUiState.Connecting
        viewModelScope.launch {
            when (val result = coordinator.startDiscogs()) {
                is AuthStart.OpenBrowser -> openUrl.emit(result.url)
                is AuthStart.Failed -> discogsTransient.value = AccountUiState.Error(result.message)
                AuthStart.CompletedInline -> Unit
            }
        }
    }

    fun cancelDiscogs() {
        discogsTransient.value = AccountUiState.Disconnected
        viewModelScope.launch { coordinator.cancelDiscogs() }
    }

    fun connectLastFm() {
        val current = state.value.lastFm
        if (current is AccountUiState.Connecting || current is AccountUiState.Connected) return
        lastFmAttempts += 1
        val attempt = lastFmAttempts
        lastFmTransient.value = AccountUiState.Connecting
        viewModelScope.launch {
            if (coordinator.hasLastFm) {
                when (val result = coordinator.startLastFm()) {
                    is AuthStart.OpenBrowser -> openUrl.emit(result.url)
                    is AuthStart.Failed -> lastFmTransient.value = AccountUiState.Error(result.message)
                    AuthStart.CompletedInline -> Unit
                }
            } else if (attempt == 1) {
                delay(1100)
                lastFmTransient.value = AccountUiState.Error(
                    pick(lang.value, "Deine Last.fm-Sitzung ist abgelaufen — bitte erneut versuchen.", "Your Last.fm session expired — please try again."),
                )
            } else {
                accounts.connectLastFm().onFailure { error ->
                    lastFmTransient.value = AccountUiState.Error(error.message ?: pick(lang.value, "Autorisierung fehlgeschlagen", "Authorization failed"))
                }
            }
        }
    }

    fun cancelLastFm() {
        lastFmTransient.value = AccountUiState.Disconnected
        viewModelScope.launch { coordinator.cancelLastFm() }
    }

    fun continueToCollection(onDone: () -> Unit) {
        if (syncing.value || !state.value.bothConnected) return
        syncing.value = true
        viewModelScope.launch {
            // Leaving demo before the refresh, so it pulls the real collection and not the
            // sample data the user may have been browsing a moment ago.
            settings.setDemoMode(false)
            collection.refresh()
            onDone()
        }
    }

    /** Fills the collection with [dev.lsy.vinylscrobbler.data.demo.DemoData] and opens it. */
    fun startDemo(onDone: () -> Unit) {
        if (syncing.value) return
        syncing.value = true
        viewModelScope.launch {
            settings.setDemoMode(true)
            collection.refresh()
            onDone()
        }
    }

    private fun connectedDiscogs(account: DiscogsAccount, lang: Lang) =
        AccountUiState.Connected(
            title = pick(lang, "Verbunden als @${account.username}", "Connected as @${account.username}"),
            meta = pick(lang, "${account.recordCount} PLATTEN · SAMMLUNG SYNCHRONISIERT", "${account.recordCount} RECORDS · COLLECTION SYNCED"),
        )

    private fun connectedLastFm(account: LastFmAccount, lang: Lang) =
        AccountUiState.Connected(
            title = pick(lang, "Scrobbling aktiv — @${account.username}", "Scrobbling active — @${account.username}"),
            meta = pick(lang, "SESSION-KEY HINTERLEGT · 0 SCROBBLES HEUTE", "SESSION KEY STORED · 0 SCROBBLES TODAY"),
        )
}
