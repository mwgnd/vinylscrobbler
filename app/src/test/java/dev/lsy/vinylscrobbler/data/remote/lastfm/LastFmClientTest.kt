package dev.lsy.vinylscrobbler.data.remote.lastfm

import com.google.gson.JsonObject
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LastFmClientTest {

    /** Records every call and answers with an "accepted" count matching the batch size. */
    private class RecordingApi : LastFmApi {
        val calls = mutableListOf<Map<String, String>>()

        override suspend fun call(params: Map<String, String>): JsonObject {
            calls += params
            val accepted = params.keys.count { it.startsWith("track[") }
            return JsonObject().apply {
                add(
                    "scrobbles",
                    JsonObject().apply {
                        add("@attr", JsonObject().apply { addProperty("accepted", accepted) })
                    },
                )
            }
        }
    }

    private fun client(api: LastFmApi) = LastFmClient(api, apiKey = "key", secret = "secret")

    @Test
    fun `a short selection is sent as one call`() = runTest {
        val api = RecordingApi()
        val accepted = client(api).scrobble("Artist", "Album", List(10) { "Track $it" }, "sk")

        assertEquals(1, api.calls.size)
        assertEquals(10, accepted)
    }

    @Test
    fun `selections over the batch limit are chunked at 50`() = runTest {
        val api = RecordingApi()
        val accepted = client(api).scrobble("Artist", "Album", List(120) { "Track $it" }, "sk")

        assertEquals(3, api.calls.size)
        assertEquals(listOf(50, 50, 20), api.calls.map { p -> p.keys.count { it.startsWith("track[") } })
        assertEquals(120, accepted)
    }

    @Test
    fun `timestamps ascend in play order across chunks`() = runTest {
        val api = RecordingApi()
        client(api).scrobble("Artist", "Album", List(60) { "Track $it" }, "sk")

        val timestamps = api.calls.flatMap { params ->
            params.filterKeys { it.startsWith("timestamp[") }
                .entries
                .sortedBy { it.key.substringAfter('[').substringBefore(']').toInt() }
                .map { it.value.toLong() }
        }

        assertEquals(60, timestamps.size)
        assertEquals(timestamps.sorted(), timestamps)
        assertTrue("no two tracks may share a timestamp", timestamps.toSet().size == timestamps.size)
    }

    @Test
    fun `an empty selection makes no network call`() = runTest {
        val api = RecordingApi()
        assertEquals(0, client(api).scrobble("Artist", "Album", emptyList(), "sk"))
        assertTrue(api.calls.isEmpty())
    }

    @Test
    fun `every track carries the album so Last_fm can file it under the release`() = runTest {
        val api = RecordingApi()
        client(api).scrobble("Artist", "Kind of Blue", List(60) { "Track $it" }, "sk")

        val albums = api.calls.flatMap { params -> params.filterKeys { it.startsWith("album[") }.values }
        assertEquals(60, albums.size)
        assertTrue(albums.all { it == "Kind of Blue" })
    }

    @Test
    fun `a blank album is left out instead of sent empty`() = runTest {
        val api = RecordingApi()
        client(api).scrobble("Artist", "   ", List(3) { "Track $it" }, "sk")
        client(api).scrobble("Artist", null, List(3) { "Track $it" }, "sk")

        assertTrue(api.calls.all { params -> params.keys.none { it.startsWith("album[") } })
    }

    @Test
    fun `every call carries the api key and a signature`() = runTest {
        val api = RecordingApi()
        client(api).scrobble("Artist", "Album", List(60) { "Track $it" }, "sk")

        assertTrue(api.calls.all { it["api_key"] == "key" })
        assertTrue(api.calls.all { it["sk"] == "sk" })
        assertTrue(api.calls.all { it["api_sig"]?.length == 32 })
    }
}
