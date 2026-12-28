package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.data.db.TrackEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class LoadTracksTest {

    private val old = listOf(track("Old", outdated = true))
    private val new = listOf(track("New"))
    private val stored = mutableListOf<List<TrackEntity>>()
    private var requests = 0

    private fun track(title: String, outdated: Boolean = false) =
        TrackEntity(recordId = 1, sideName = "A", position = "A1", title = title, sortIndex = 0, outdated = outdated)

    private suspend fun load(
        cached: List<TrackEntity>,
        canFetch: Boolean = true,
        answer: () -> List<TrackEntity> = { new },
    ) = loadTracks(cached, canFetch, fetch = { requests++; answer() }, store = { stored += it })

    @Test
    fun `an empty cache is filled`() = runTest {
        assertEquals(new, load(cached = emptyList()))
        assertEquals(listOf(new), stored)
    }

    @Test
    fun `a current cache is used without a request`() = runTest {
        assertEquals(new, load(cached = new))
        assertEquals(0, requests)
    }

    @Test
    fun `an outdated cache is replaced after a successful fetch`() = runTest {
        assertEquals(new, load(cached = old))
        assertEquals(listOf(new), stored)
    }

    @Test
    fun `an outdated cache survives a failed fetch`() = runTest {
        assertEquals(old, load(cached = old) { throw IOException("offline") })
        assertTrue(stored.isEmpty())
    }

    @Test
    fun `an outdated cache survives an empty answer`() = runTest {
        assertEquals(old, load(cached = old) { emptyList() })
        assertTrue(stored.isEmpty())
    }

    @Test
    fun `a slow answer does not hold back an outdated cache`() = runTest {
        val shown = loadTracks(old, canFetch = true, fetch = { delay(10_000); new }, store = { stored += it })

        assertEquals(old, shown)
        assertEquals(3_000L, currentTime)
        assertTrue(stored.isEmpty())
    }

    @Test
    fun `without a cache a slow answer is worth waiting for`() = runTest {
        assertEquals(new, loadTracks(emptyList(), canFetch = true, fetch = { delay(10_000); new }, store = { stored += it }))
    }

    @Test
    fun `demo records never fetch`() = runTest {
        assertEquals(old, load(cached = old, canFetch = false))
        assertEquals(0, requests)
    }

    @Test
    fun `leaving the screen cancels instead of falling back`() = runTest {
        try {
            load(cached = old) { throw CancellationException("left") }
        } catch (expected: CancellationException) {
            return@runTest
        }
        fail("cancellation was swallowed")
    }
}
