package dev.lsy.vinylscrobbler.data.repository

import com.google.gson.JsonObject
import dev.lsy.vinylscrobbler.MemoryScrobbleDao
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmApi
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.data.stats.CountedTrack
import dev.lsy.vinylscrobbler.data.stats.ScrobbleCounter
import dev.lsy.vinylscrobbler.domain.model.LastFmAccount
import dev.lsy.vinylscrobbler.domain.model.Track
import dev.lsy.vinylscrobbler.memorySettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** When a scrobble is counted for the anonymous statistics, and when it is not. */
class ScrobbleCountingTest {

    private class Counted(val album: String?, val tracks: List<CountedTrack>)

    private val settings = memorySettings()
    private val dao = MemoryScrobbleDao()
    private val counted = mutableListOf<Counted>()
    private val counter = ScrobbleCounter { album, tracks -> counted += Counted(album, tracks) }
    private val tracks = listOf(Track("A1", "One"), Track("A2", "Two", artist = "Guest"))

    private fun lastFm(accepted: Int? = 2) = LastFmClient(
        object : LastFmApi {
            override suspend fun call(params: Map<String, String>): JsonObject {
                if (accepted == null) throw IOException("offline")
                val attr = JsonObject().apply { addProperty("accepted", accepted) }
                return JsonObject().apply { add("scrobbles", JsonObject().apply { add("@attr", attr) }) }
            }
        },
        apiKey = "key",
        secret = "secret",
    )

    private suspend fun scrobble(client: LastFmClient? = lastFm(), counter: ScrobbleCounter? = this.counter): Result<Int> {
        settings.setLastFmConnected(LastFmAccount("someone"), "sk")
        return ScrobbleRepository(client, settings, dao, counter).scrobble("Artist", "Album", tracks)
    }

    @Test
    fun `a scrobble counts unless the user switched it off`() = runTest {
        scrobble()

        assertEquals("Album", counted.single().album)
        assertEquals(listOf(CountedTrack("Artist", "One"), CountedTrack("Guest", "Two")), counted.single().tracks)
    }

    @Test
    fun `switching off works from the next scrobble on, and back`() = runTest {
        settings.setAnonymousStats(false)
        assertEquals(2, scrobble().getOrNull())
        assertTrue(counted.isEmpty())

        settings.setAnonymousStats(true)
        scrobble()
        assertEquals(1, counted.size)
    }

    @Test
    fun `the demo never counts`() = runTest {
        settings.setDemoMode(true)
        scrobble()
        settings.setDemoMode(false)
        scrobble(client = null)

        assertTrue(counted.isEmpty())
    }

    @Test
    fun `the confirmation can tell the demo from a real scrobble`() = runTest {
        assertFalse(ScrobbleRepository(lastFm(), settings, dao).isDemo())
        assertTrue(ScrobbleRepository(null, settings, dao).isDemo())

        settings.setDemoMode(true)
        assertTrue(ScrobbleRepository(lastFm(), settings, dao).isDemo())
    }

    @Test
    fun `a scrobble last fm did not take does not count`() = runTest {
        assertTrue(scrobble(lastFm(accepted = null)).isFailure)
        assertEquals(0, scrobble(lastFm(accepted = 0)).getOrNull())

        assertTrue(counted.isEmpty())
    }

    @Test
    fun `trouble with the counter leaves the scrobble alone`() = runTest {
        val result = scrobble(counter = { _, _ -> error("broken") })

        assertEquals(2, result.getOrNull())
        assertEquals(2, dao.scrobbles.value.size)
    }

    @Test
    fun `an app without a counter scrobbles as before`() = runTest {
        assertEquals(2, scrobble(counter = null).getOrNull())
    }

    @Test
    fun `erasing all data does not switch the statistics back on`() = runTest {
        assertTrue(settings.anonymousStats.first())
        settings.setAnonymousStats(false)
        settings.resetAll()
        assertFalse(settings.anonymousStats.first())
    }
}
