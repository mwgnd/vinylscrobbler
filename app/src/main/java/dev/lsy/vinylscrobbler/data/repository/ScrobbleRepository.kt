package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.data.db.ScrobbleDao
import dev.lsy.vinylscrobbler.data.db.ScrobbleEntity
import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.data.remote.lastfm.ScrobbleTrack
import dev.lsy.vinylscrobbler.data.stats.CountedTrack
import dev.lsy.vinylscrobbler.data.stats.ScrobbleCounter
import dev.lsy.vinylscrobbler.domain.model.Scrobble
import dev.lsy.vinylscrobbler.domain.model.Track
import dev.lsy.vinylscrobbler.data.log.ActivityLog
import dev.lsy.vinylscrobbler.i18n.CurrentLang
import dev.lsy.vinylscrobbler.i18n.pick
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ScrobbleRepository(
    private val lastFm: LastFmClient?,
    private val settings: SettingsStore,
    private val scrobbleDao: ScrobbleDao,
    private val counter: ScrobbleCounter? = null,
) {

    fun observeRecent(): Flow<List<Scrobble>> =
        scrobbleDao.observeRecent().map { entities ->
            entities.map { Scrobble(it.artist, it.track, it.timestamp) }
        }

    fun observeCount(): Flow<Int> = scrobbleDao.observeCount()

    suspend fun clearHistory() = scrobbleDao.clear()

    /** True when a scrobble stays on the device, in the demo and in builds without Last.fm keys. */
    suspend fun isDemo(): Boolean = lastFm == null || settings.demoMode.first()

    suspend fun scrobble(artist: String, album: String?, tracks: List<Track>): Result<Int> {
        val result = runCatching {
            // Demo runs never reach Last.fm — the history below is written either way so the
            // scrobble screen still shows what a real run would produce.
            val count = if (lastFm == null || isDemo()) {
                delay(1200)
                tracks.size
            } else {
                val sessionKey = settings.lastFmSessionKey.first()
                    ?: error(pick(CurrentLang.value, "Last.fm ist nicht verbunden.", "Last.fm is not connected."))
                lastFm.scrobble(artist, album, tracks.map { ScrobbleTrack(it.title, it.artist) }, sessionKey)
                    .also { accepted -> if (accepted > 0) countAnonymously(artist, album, tracks) }
            }
            val now = System.currentTimeMillis()
            val entities = tracks.mapIndexed { index, track ->
                ScrobbleEntity(
                    artist = track.artist ?: artist,
                    track = track.title,
                    timestamp = now - index * 1000L,
                )
            }
            if (entities.isNotEmpty()) scrobbleDao.insertAll(entities)
            count
        }
        result.onSuccess { n ->
            ActivityLog.info("Scrobble", pick(CurrentLang.value, "$n gescrobbelt · $artist", "$n scrobbled · $artist"))
        }.onFailure { t ->
            ActivityLog.error("Scrobble", pick(CurrentLang.value, "Scrobble fehlgeschlagen: ${t.message}", "Scrobble failed: ${t.message}"))
        }
        return result
    }

    /** Adds to the anonymous statistics if the user lets it. The scrobble stands whatever happens here. */
    private suspend fun countAnonymously(artist: String, album: String?, tracks: List<Track>) {
        val counter = counter ?: return
        if (!settings.anonymousStats.first()) return
        runCatching { counter.count(album, tracks.map { CountedTrack(it.artist ?: artist, it.title) }) }
    }
}
