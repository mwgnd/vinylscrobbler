package dev.lsy.vinylscrobbler.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lsy.vinylscrobbler.data.auth.AuthCoordinator
import dev.lsy.vinylscrobbler.data.auth.AuthStart
import dev.lsy.vinylscrobbler.data.repository.AccountsRepository
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.domain.model.DiscogsAccount
import dev.lsy.vinylscrobbler.domain.model.LastFmAccount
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
) {
    val bothConnected: Boolean
        get() = discogs is AccountUiState.Connected && lastFm is AccountUiState.Connected
}

class ConnectViewModel(
    private val accounts: AccountsRepository,
    private val collection: CollectionRepository,
    private val coordinator: AuthCoordinator,
) : ViewModel() {

    private val discogsTransient = MutableStateFlow<AccountUiState>(AccountUiState.Disconnected)
    private val lastFmTransient = MutableStateFlow<AccountUiState>(AccountUiState.Disconnected)
    private val syncing = MutableStateFlow(false)

    private val openUrl = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openUrlEvents = openUrl.asSharedFlow()

    private var lastFmAttempts = 0

    val state: StateFlow<ConnectUiState> = combine(
        combine(accounts.discogsAccount, discogsTransient) { account, transient ->
            if (account != null) connectedDiscogs(account) else transient
        },
        combine(accounts.lastFmAccount, lastFmTransient) { account, transient ->
            if (account != null) connectedLastFm(account) else transient
        },
        syncing,
    ) { discogs, lastFm, sync ->
        ConnectUiState(discogs = discogs, lastFm = lastFm, syncingCollection = sync)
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
                lastFmTransient.value = AccountUiState.Error("Deine Last.fm-Sitzung ist abgelaufen — bitte erneut versuchen.")
            } else {
                accounts.connectLastFm().onFailure { error ->
                    lastFmTransient.value = AccountUiState.Error(error.message ?: "Autorisierung fehlgeschlagen")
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
            collection.refresh()
            onDone()
        }
    }

    private fun connectedDiscogs(account: DiscogsAccount) =
        AccountUiState.Connected(
            title = "Verbunden als @${account.username}",
            meta = "${account.recordCount} PLATTEN · SAMMLUNG SYNCHRONISIERT",
        )

    private fun connectedLastFm(account: LastFmAccount) =
        AccountUiState.Connected(
            title = "Scrobbling aktiv — @${account.username}",
            meta = "SESSION-KEY HINTERLEGT · 0 SCROBBLES HEUTE",
        )
}
