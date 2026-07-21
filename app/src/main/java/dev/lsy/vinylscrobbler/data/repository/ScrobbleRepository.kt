package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.data.db.ScrobbleDao
import dev.lsy.vinylscrobbler.data.db.ScrobbleEntity
import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.domain.model.Scrobble
import dev.lsy.vinylscrobbler.domain.model.Track
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ScrobbleRepository(
    private val lastFm: LastFmClient?,
    private val settings: SettingsStore,
    private val scrobbleDao: ScrobbleDao,
) {

    fun observeRecent(): Flow<List<Scrobble>> =
        scrobbleDao.observeRecent().map { entities ->
            entities.map { Scrobble(it.artist, it.track, it.timestamp) }
        }

    fun observeCount(): Flow<Int> = scrobbleDao.observeCount()

    suspend fun clearHistory() = scrobbleDao.clear()

    suspend fun scrobble(artist: String, tracks: List<Track>): Result<Int> = runCatching {
        val count = if (lastFm == null) {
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
        val now = System.currentTimeMillis()
        val entities = tracks.mapIndexed { index, track ->
            ScrobbleEntity(
                artist = artist,
                track = track.title,
                timestamp = now - index * 1000L,
            )
        }
        if (entities.isNotEmpty()) scrobbleDao.insertAll(entities)
        count
    }
}
