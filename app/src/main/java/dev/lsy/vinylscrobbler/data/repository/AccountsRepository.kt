package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsApi
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.domain.model.DiscogsAccount
import dev.lsy.vinylscrobbler.domain.model.LastFmAccount
import dev.lsy.vinylscrobbler.i18n.CurrentLang
import dev.lsy.vinylscrobbler.i18n.pick
import kotlinx.coroutines.delay

class AccountsRepository(
    private val discogs: DiscogsApi?,
    private val lastFm: LastFmClient?,
    private val settings: SettingsStore,
) {

    val demoMode = discogs == null || lastFm == null

    val discogsAccount = settings.discogsAccount
    val lastFmAccount = settings.lastFmAccount

    suspend fun connectDiscogs(): Result<DiscogsAccount> = runCatching {
        if (discogs == null) {
            delay(1300)
            DiscogsAccount(username = "manuel", recordCount = 40).also {
                settings.setDiscogsConnected(it)
            }
        } else {
            val identity = discogs.identity()
            DiscogsAccount(username = identity.username, recordCount = 0).also {
                settings.setDiscogsConnected(it)
            }
        }
    }

    suspend fun connectLastFm(): Result<LastFmAccount> = runCatching {
        if (lastFm == null) {
            delay(1100)
            LastFmAccount(username = "manuel", scrobbleCount = 1284).also {
                settings.setLastFmConnected(it, sessionKey = "demo-session-key")
            }
        } else {
            error(
                pick(
                    CurrentLang.value,
                    "Last.fm-Web-Auth ist noch nicht verdrahtet (API-Key + mob.auth.getSession).",
                    "Last.fm web auth is not wired up yet (API key + mob.auth.getSession).",
                ),
            )
        }
    }

    suspend fun disconnectDiscogs() = settings.disconnectDiscogs()

    suspend fun disconnectLastFm() = settings.disconnectLastFm()
}
