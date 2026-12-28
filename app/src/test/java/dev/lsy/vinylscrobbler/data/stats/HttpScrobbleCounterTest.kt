package dev.lsy.vinylscrobbler.data.stats

import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

class HttpScrobbleCounterTest {

    private val requests = CopyOnWriteArrayList<Request>()

    /** Counts through the real client, with [answer] in place of the network, and waits for it to finish. */
    private fun count(
        album: String?,
        tracks: List<CountedTrack>,
        answer: (Interceptor.Chain) -> Response = { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(204).message("")
                .body("".toResponseBody()).build()
        },
    ) {
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            requests += chain.request()
            answer(chain)
        }.build()
        HttpScrobbleCounter(http, "https://counter.example/".toHttpUrl(), "token").count(album, tracks)
        http.dispatcher.executorService.shutdown()
        assertTrue(http.dispatcher.executorService.awaitTermination(5, TimeUnit.SECONDS))
    }

    private fun Request.text() = Buffer().also { body!!.writeTo(it) }.readUtf8()

    private fun Request.titles() = JsonParser.parseString(text()).asJsonObject.getAsJsonArray("tracks")
        .map { it.asJsonObject["title"].asString }

    @Test
    fun `a record goes out as one message with nothing but the music in it`() {
        count("Kind of Blue", listOf(CountedTrack("Miles Davis", "So What"), CountedTrack("Miles Davis", "Blue in Green")))

        val request = requests.single()
        assertEquals("POST", request.method)
        // The very message the counter is tested with, see counter/test/index.test.js.
        assertEquals(
            """{"album":"Kind of Blue","tracks":[{"artist":"Miles Davis","title":"So What"},{"artist":"Miles Davis","title":"Blue in Green"}]}""",
            request.text(),
        )
    }

    @Test
    fun `the request says which app it is and nothing about the device`() {
        count("LP", listOf(CountedTrack("A", "One")))

        val headers = requests.single().headers
        assertEquals(setOf("user-agent", "x-app-token"), headers.names().map { it.lowercase() }.toSet())
        assertEquals("VinylScrobbler/1.0", headers["User-Agent"])
        assertEquals("token", headers["X-App-Token"])
    }

    @Test
    fun `a box set is split so that every track counts`() {
        val titles = List(120) { "Track $it" }
        count("Box", titles.map { CountedTrack("A", it) })

        assertEquals(listOf(20, 50, 50), requests.map { it.titles().size }.sorted())
        assertEquals(titles.toSet(), requests.flatMap { it.titles() }.toSet())
    }

    @Test
    fun `tracks without a name are left out instead of spoiling the rest`() {
        count("LP", listOf(CountedTrack("A", " "), CountedTrack("", "One"), CountedTrack("A", "Two")))
        assertEquals(listOf("Two"), requests.single().titles())
    }

    @Test
    fun `nothing to count means no request`() {
        count("LP", emptyList())
        count("LP", listOf(CountedTrack("A", "")))
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `a record without a title still counts`() {
        count(null, listOf(CountedTrack("A", "One")))
        assertEquals("""{"album":"","tracks":[{"artist":"A","title":"One"}]}""", requests.single().text())
    }

    @Test
    fun `a counter that cannot be reached is asked once and then forgotten`() {
        count("LP", listOf(CountedTrack("A", "One"))) { throw IOException("offline") }
        assertEquals(1, requests.size)
    }

    @Test
    fun `an address that is missing or not encrypted switches counting off`() {
        val http = OkHttpClient()
        assertNull(HttpScrobbleCounter.create(http, "", "token"))
        assertNull(HttpScrobbleCounter.create(http, "https://counter.example/", ""))
        assertNull(HttpScrobbleCounter.create(http, "counter.example", "token"))
        assertNull(HttpScrobbleCounter.create(http, "http://counter.example/", "token"))
        assertTrue(HttpScrobbleCounter.create(http, "https://counter.example/", "token") != null)
    }
}
