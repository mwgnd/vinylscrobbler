package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsArtist
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsImage
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsRelease
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsSearchApi
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsSearchResponse
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsSearchResult
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsTrack
import dev.lsy.vinylscrobbler.domain.model.HitKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class SearchRepositoryTest {

    /** Plays [answers] back in order and repeats the last one; every request is noted in [requests]. */
    private class FakeDiscogs(vararg val answers: () -> Any) : DiscogsSearchApi {
        val requests = mutableListOf<String>()
        private fun next(request: String): Any {
            requests += request
            return answers[minOf(requests.size, answers.size) - 1]()
        }
        override suspend fun search(query: String, type: String, format: String, perPage: Int) =
            next("search $type $format $perPage $query") as DiscogsSearchResponse
        override suspend fun master(id: Long) = next("master $id") as DiscogsRelease
        override suspend fun release(id: Long) = next("release $id") as DiscogsRelease
    }

    private fun result(id: Long, title: String, masterId: Long? = null, cover: String? = null) =
        DiscogsSearchResult(id = id, title = title, masterId = masterId, coverImage = cover)
    private fun found(vararg results: DiscogsSearchResult): () -> Any = { DiscogsSearchResponse(results.toList()) }
    private fun fails(error: Throwable): () -> Any = { throw error }
    private val limitReached = fails(HttpException(Response.error<Any>(429, "".toResponseBody(null))))
    private val kindOfBlue = DiscogsRelease(
        id = 5460,
        title = "Kind Of Blue",
        tracklist = listOf(
            DiscogsTrack(position = "A1", title = "So What", type = "track"),
            DiscogsTrack(position = "B1", title = "All Blues", type = "track"),
        ),
        artists = listOf(DiscogsArtist("Miles Davis (3)")),
        images = listOf(DiscogsImage("https://i.discogs.com/kob.jpg")),
    )

    private fun Result<*>.failure() = (exceptionOrNull() as SearchException).failure

    @Test
    fun `records asks for vinyl pressings and ranks them`() = runTest {
        val api = FakeDiscogs(found(result(1, "Charles Lloyd - Nirvana"), result(2, "Nirvana (2) - Bleach")))

        val hits = SearchRepository(api).records("nirvana").getOrThrow().hits

        assertEquals(listOf("search release Vinyl 100 nirvana"), api.requests)
        assertEquals(listOf("Nirvana" to "Bleach", "Charles Lloyd" to "Nirvana"), hits.map { it.artist to it.title })
        assertTrue(hits.all { it.kind == HitKind.PRESSING })
    }

    @Test
    fun `the pressings of an album become one hit, records without album stay apart`() = runTest {
        val api = FakeDiscogs(
            found(
                result(1, "A - First Pressing", masterId = 5460),
                result(2, "A - Zero", masterId = 0),
                result(3, "A - Repress", masterId = 5460),
                result(4, "A - None", masterId = null),
            ),
        )

        val hits = SearchRepository(api).records("a").getOrThrow().hits

        assertEquals(listOf(1L, 2L, 4L), hits.map { it.id })
        assertEquals(listOf(5460L, null, null), hits.map { it.albumId })
    }

    @Test
    fun `a full page means there may be more`() = runTest {
        fun page(size: Int) = found(*Array(size) { result(it + 1L, "A - T$it") })

        assertFalse(SearchRepository(FakeDiscogs(page(100))).records("a").getOrThrow().complete)
        assertTrue(SearchRepository(FakeDiscogs(page(99))).records("a").getOrThrow().complete)
    }

    @Test
    fun `more albums asks for vinyl masters`() = runTest {
        val api = FakeDiscogs(found(result(5460, "Miles Davis - Kind Of Blue")))

        val hit = SearchRepository(api).moreAlbums("miles").getOrThrow().single()

        assertEquals(listOf("search master Vinyl 50 miles"), api.requests)
        assertEquals(HitKind.ALBUM to 5460L, hit.kind to hit.id)
    }

    @Test
    fun `a spacer image counts as no cover`() = runTest {
        val api = FakeDiscogs(
            found(
                result(1, "A - T", cover = "https://st.discogs.com/abc/images/spacer.gif"),
                result(2, "A - T", cover = "https://i.discogs.com/real.jpg"),
            ),
        )

        val hits = SearchRepository(api).records("a t").getOrThrow().hits

        assertNull(hits[0].coverUrl)
        assertEquals("https://i.discogs.com/real.jpg", hits[1].coverUrl)
    }

    @Test
    fun `album details become a record with sides`() = runTest {
        val api = FakeDiscogs({ kindOfBlue })

        val record = SearchRepository(api).record(HitKind.ALBUM, 5460).getOrThrow()

        assertEquals(listOf("master 5460"), api.requests)
        assertEquals("Miles Davis", record.artist)
        assertEquals("Kind Of Blue", record.title)
        assertEquals("https://i.discogs.com/kob.jpg", record.coverUrl)
        assertEquals(listOf("A", "B"), record.sides.map { it.name })
    }

    @Test
    fun `a pressing is loaded as a release`() = runTest {
        val api = FakeDiscogs({ kindOfBlue })

        SearchRepository(api).record(HitKind.PRESSING, 9).getOrThrow()

        assertEquals(listOf("release 9"), api.requests)
    }

    @Test
    fun `a full limit is retried once after five seconds`() = runTest {
        val api = FakeDiscogs(limitReached, found(result(1, "A - T")))

        assertEquals(1, SearchRepository(api).records("a t").getOrThrow().hits.size)
        assertEquals(5000L, currentTime)
    }

    @Test
    fun `a limit that stays full is reported`() = runTest {
        val api = FakeDiscogs(limitReached)

        assertEquals(SearchFailure.RATE_LIMIT, SearchRepository(api).records("a").failure())
        assertEquals(2, api.requests.size)
    }

    @Test
    fun `other errors are reported at once`() = runTest {
        val api = FakeDiscogs(fails(IOException("offline")))

        assertEquals(SearchFailure.OTHER, SearchRepository(api).records("a").failure())
        assertEquals(1, api.requests.size)
    }

    @Test
    fun `cancellation is not turned into a failure`() = runTest {
        val repository = SearchRepository(FakeDiscogs(fails(CancellationException("typed on"))))
        try {
            repository.records("a")
        } catch (expected: CancellationException) {
            return@runTest
        }
        fail("cancellation was swallowed")
    }

    @Test
    fun `repeating a search costs no request`() = runTest {
        val api = FakeDiscogs(found(result(1, "A - T")))
        val repository = SearchRepository(api)

        val first = repository.records("Miles Davis").getOrThrow()

        assertEquals(first, repository.records(" miles davis").getOrThrow())
        assertEquals(1, api.requests.size)
        repository.moreAlbums("miles davis")
        assertEquals("pressings and albums are remembered apart", 2, api.requests.size)
    }

    @Test
    fun `reopening a record costs no request`() = runTest {
        val api = FakeDiscogs({ kindOfBlue })
        val repository = SearchRepository(api)

        repeat(2) { repository.record(HitKind.ALBUM, 5460).getOrThrow() }

        assertEquals(1, api.requests.size)
    }

    @Test
    fun `failures are not remembered`() = runTest {
        val api = FakeDiscogs(fails(IOException("offline")), found(result(1, "A - T")))
        val repository = SearchRepository(api)

        assertTrue(repository.records("a").isFailure)
        assertTrue(repository.records("a").isSuccess)
    }

    @Test
    fun `without api keys the demo records are searched`() = runTest {
        val repository = SearchRepository(api = null)

        val hit = repository.records("miles").getOrThrow().also { assertTrue(it.complete) }.hits.single()

        assertEquals("Kind of Blue", hit.title)
        assertEquals(5, repository.record(hit.kind, hit.id).getOrThrow().trackCount)
    }
}
