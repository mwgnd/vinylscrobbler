package dev.lsy.vinylscrobbler.data.stats

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException

data class CountedTrack(val artist: String, val title: String)

/** Adds scrobbled tracks to the anonymous statistics. */
fun interface ScrobbleCounter {
    /** Returns at once. Whether the count arrives is nobody's concern but the statistics'. */
    fun count(album: String?, tracks: List<CountedTrack>)
}

/**
 * Sends the counts to the worker in `counter/`. Artist, album and titles are all it says: no user,
 * no device, no time. A count that does not get through is dropped, not kept for later.
 */
class HttpScrobbleCounter(
    private val http: OkHttpClient,
    private val url: HttpUrl,
    private val token: String,
) : ScrobbleCounter {

    override fun count(album: String?, tracks: List<CountedTrack>) {
        tracks.filter { it.artist.isNotBlank() && it.title.isNotBlank() }
            .chunked(MAX_TRACKS)
            .forEach { http.newCall(request(album.orEmpty(), it)).enqueue(Forget) }
    }

    private fun request(album: String, tracks: List<CountedTrack>): Request {
        val message = JsonObject().apply {
            addProperty("album", album)
            add("tracks", JsonArray().apply {
                tracks.forEach { track ->
                    add(JsonObject().apply {
                        addProperty("artist", track.artist)
                        addProperty("title", track.title)
                    })
                }
            })
        }
        return Request.Builder()
            .url(url)
            .header("User-Agent", "VinylScrobbler/1.0")
            .header("X-App-Token", token)
            .post(message.toString().toRequestBody(JSON))
            .build()
    }

    private object Forget : Callback {
        override fun onFailure(call: Call, e: IOException) = Unit
        override fun onResponse(call: Call, response: Response) = response.close()
    }

    companion object {
        /** What the worker takes in one message. */
        private const val MAX_TRACKS = 50
        private val JSON = "application/json".toMediaType()

        /** Null when the build has no counter to talk to, as in every build made from the public source. */
        fun create(http: OkHttpClient, url: String, token: String): HttpScrobbleCounter? {
            val address = url.toHttpUrlOrNull()?.takeIf { it.isHttps } ?: return null
            return if (token.isBlank()) null else HttpScrobbleCounter(http, address, token)
        }
    }
}
