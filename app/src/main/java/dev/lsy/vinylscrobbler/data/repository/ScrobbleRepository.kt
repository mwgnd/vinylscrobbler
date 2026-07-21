package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.domain.model.Track
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

class ScrobbleRepository(
    private val lastFm: LastFmClient?,
    private val settings: SettingsStore,
) {

    suspend fun scrobble(artist: String, tracks: List<Track>): Result<Int> = runCatching {
        if (lastFm == null) {
            delay(1200)
            settings.addScrobbles(tracks.size)
            tracks.size
        } else {
            val sessionKey = settings.lastFmSessionKey.first()
                ?: error("Kein Last.fm-Session-Key hinterlegt.")
            val accepted = lastFm.scrobble(artist, tracks.map { it.title }, sessionKey)
            settings.addScrobbles(accepted)
            accepted
        }
    }
}
