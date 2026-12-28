package dev.lsy.vinylscrobbler.data.auth

import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsApi
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsOAuthClient
import dev.lsy.vinylscrobbler.data.remote.discogs.oauthEncode
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.data.remote.lastfm.lastFmFailure
import dev.lsy.vinylscrobbler.data.repository.AccountsRepository
import dev.lsy.vinylscrobbler.domain.model.DiscogsAccount
import dev.lsy.vinylscrobbler.domain.model.LastFmAccount
import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.i18n.LanguagePref
import dev.lsy.vinylscrobbler.i18n.pick
import dev.lsy.vinylscrobbler.data.log.ActivityLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

sealed interface AuthStart {
    data object CompletedInline : AuthStart
    data class OpenBrowser(val url: String) : AuthStart
    data class Failed(val message: String) : AuthStart
}

class AuthCoordinator(
    private val settings: SettingsStore,
    private val accounts: AccountsRepository,
    private val discogsOAuth: DiscogsOAuthClient?,
    private val discogsApi: DiscogsApi?,
    private val lastFm: LastFmClient?,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile private var lang: Lang = Lang.DE

    init {
        scope.launch {
            settings.languagePref.collect { pref ->
                lang = when (pref) {
                    LanguagePref.DE -> Lang.DE
                    LanguagePref.EN -> Lang.EN
                    LanguagePref.SYSTEM -> if (Locale.getDefault().language == "de") Lang.DE else Lang.EN
                }
            }
        }
    }

    private val _discogsError = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val discogsError: SharedFlow<String> = _discogsError.asSharedFlow()

    private val _lastFmError = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val lastFmError: SharedFlow<String> = _lastFmError.asSharedFlow()

    init {
        scope.launch { _discogsError.collect { ActivityLog.error("Discogs", it) } }
        scope.launch { _lastFmError.collect { ActivityLog.error("Last.fm", it) } }
    }

    @Volatile var discogsBrowserOpen: Boolean = false
        private set

    @Volatile var lastFmBrowserOpen: Boolean = false
        private set

    private var lastFmPollJob: Job? = null

    val hasDiscogs: Boolean = discogsOAuth != null && discogsApi != null
    val hasLastFm: Boolean = lastFm != null

    suspend fun hasPendingDiscogs(): Boolean = settings.getDiscogsRequestToken() != null

    suspend fun pendingLastFmToken(): String? = settings.getLastFmRequestToken()

    suspend fun startDiscogs(): AuthStart {
        if (!hasDiscogs) {
            scope.launch { accounts.connectDiscogs() }
            return AuthStart.CompletedInline
        }
        return try {
            val (token, secret) = withContext(Dispatchers.IO) { discogsOAuth!!.requestToken() }
            settings.setDiscogsRequestToken(token, secret)
            discogsBrowserOpen = true
            AuthStart.OpenBrowser("https://www.discogs.com/oauth/authorize?oauth_token=${oauthEncode(token)}")
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            AuthStart.Failed(t.message ?: pick(lang, "Die Anmeldung bei Discogs hat nicht geklappt.", "The Discogs sign-in failed."))
        }
    }

    suspend fun startLastFm(): AuthStart {
        if (!hasLastFm) {
            scope.launch { accounts.connectLastFm() }
            return AuthStart.CompletedInline
        }
        val lf = lastFm!!
        return try {
            val token = withContext(Dispatchers.IO) { lf.getToken() }
            settings.setLastFmRequestToken(token)
            lastFmBrowserOpen = true
            pollLastFm(token)
            AuthStart.OpenBrowser(lf.authorizeUrl(token))
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            AuthStart.Failed(t.message ?: pick(lang, "Die Anmeldung bei Last.fm hat nicht geklappt.", "The Last.fm sign-in failed."))
        }
    }

    fun resumeLastFmPoll(token: String) {
        if (hasLastFm) pollLastFm(token)
    }

    /**
     * Finishes the Discogs handshake for a callback deep link. Runs in this coordinator's own
     * process-wide scope, not the caller's: the activity that receives the link may be recreated
     * (rotation) or finished while the access token is being exchanged, and cancelling that
     * exchange would throw away the single-use request token and fail the whole sign-in.
     */
    fun handleDiscogsCallback(rtFromCallback: String?, verifier: String?) {
        scope.launch { completeDiscogs(rtFromCallback, verifier) }
    }

    private suspend fun completeDiscogs(rtFromCallback: String?, verifier: String?) {
        discogsBrowserOpen = false
        if (verifier.isNullOrBlank()) {
            settings.clearDiscogsRequestToken()
            _discogsError.emit(pick(lang, "Du hast die Anmeldung bei Discogs abgebrochen.", "You cancelled the Discogs sign-in."))
            return
        }
        if (!hasDiscogs) {
            settings.clearDiscogsRequestToken()
            _discogsError.emit(pick(lang, "Discogs-Schlüssel nicht konfiguriert.", "Discogs keys not configured."))
            return
        }
        val oauth = discogsOAuth!!
        val api = discogsApi!!
        val stored = settings.getDiscogsRequestToken()
        if (stored == null) {
            _discogsError.emit(pick(lang, "Die Anmeldung ist abgelaufen. Versuch es noch einmal.", "The sign-in expired. Please try again."))
            return
        }
        val (rtToken, rtSecret) = stored
        // The callback must echo the request token we started with — otherwise the deep link came
        // from somewhere other than the browser session we opened. The pending token is
        // deliberately kept: a foreign callback must not be able to cancel a legitimate in-flight
        // authorization, which can still complete afterwards.
        if (rtFromCallback != null && rtFromCallback != rtToken) {
            _discogsError.emit(pick(lang, "Die Antwort von Discogs passt nicht zu dieser Anmeldung und wurde ignoriert.", "The answer from Discogs does not match this sign-in and was ignored."))
            return
        }
        try {
            val (accessToken, accessSecret) = withContext(Dispatchers.IO) {
                oauth.accessToken(rtToken, rtSecret, verifier)
            }
            settings.setDiscogsAccessToken(accessToken, accessSecret)
            val username = withContext(Dispatchers.IO) { api.identity().username }
            val count = runCatching {
                withContext(Dispatchers.IO) { api.collection(username, perPage = 1, page = 1).pagination?.items ?: 0 }
            }.getOrDefault(0)
            settings.setDiscogsConnected(DiscogsAccount(username, count))
            ActivityLog.info("Discogs", pick(lang, "Verbunden als @$username · $count Platten", "Connected as @$username · $count records"))
            settings.clearDiscogsRequestToken()
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            settings.clearDiscogsRequestToken()
            _discogsError.emit(t.message ?: pick(lang, "Die Anmeldung bei Discogs hat nicht geklappt.", "The Discogs sign-in failed."))
        }
    }

    suspend fun cancelDiscogs() {
        discogsBrowserOpen = false
        settings.clearDiscogsRequestToken()
    }

    suspend fun cancelLastFm() {
        lastFmPollJob?.cancel()
        lastFmBrowserOpen = false
        settings.clearLastFmRequestToken()
    }

    private fun pollLastFm(token: String) {
        lastFmPollJob?.cancel()
        val lf = lastFm!!
        lastFmPollJob = scope.launch {
            val deadline = System.currentTimeMillis() + POLL_TIMEOUT_MILLIS
            while (isActive && System.currentTimeMillis() < deadline) {
                try {
                    val session = withContext(Dispatchers.IO) { lf.getSession(token) }
                    settings.setLastFmConnected(
                        account = LastFmAccount(session.username),
                        sessionKey = session.sessionKey,
                    )
                    ActivityLog.info("Last.fm", pick(lang, "Verbunden als @${session.username}", "Connected as @${session.username}"))
                    settings.clearLastFmRequestToken()
                    lastFmBrowserOpen = false
                    return@launch
                } catch (c: CancellationException) {
                    throw c
                } catch (t: Throwable) {
                    val failure = t.lastFmFailure()
                    if (failure.code in PERMANENT_LASTFM_CODES) {
                        settings.clearLastFmRequestToken()
                        lastFmBrowserOpen = false
                        _lastFmError.emit(
                            failure.message ?: t.message
                                ?: pick(lang, "Die Anmeldung bei Last.fm hat nicht geklappt.", "The Last.fm sign-in failed."),
                        )
                        return@launch
                    }
                }
                delay(POLL_INTERVAL_MILLIS)
            }
            settings.clearLastFmRequestToken()
            lastFmBrowserOpen = false
            _lastFmError.emit(pick(lang, "Die Freigabe bei Last.fm hat zu lange gedauert. Versuch es noch einmal.", "The approval at Last.fm took too long. Please try again."))
        }
    }

    private companion object {
        const val POLL_INTERVAL_MILLIS = 2500L
        const val POLL_TIMEOUT_MILLIS = 6 * 60 * 1000L
        val PERMANENT_LASTFM_CODES = setOf(4, 13, 26)
    }
}
