package dev.lsy.vinylscrobbler.data.remote.lastfm

import java.security.MessageDigest

data class LastFmSession(val username: String, val sessionKey: String)

/** A track to scrobble. [artist] is set only when it differs from the record's artist. */
data class ScrobbleTrack(val title: String, val artist: String? = null)

class LastFmClient(
    private val api: LastFmApi,
    private val apiKey: String,
    private val secret: String,
) {

    suspend fun getSession(token: String): LastFmSession {
        val response = api.call(signed("method" to "auth.getSession", "token" to token))
        val session = response.getAsJsonObject("session")
        return LastFmSession(
            username = session.get("name").asString,
            sessionKey = session.get("key").asString,
        )
    }

    fun authorizeUrl(token: String): String =
        "https://www.last.fm/api/auth/?api_key=$apiKey&token=" +
            java.net.URLEncoder.encode(token, "UTF-8")

    suspend fun getToken(): String {
        val response = api.call(signed("method" to "auth.getToken"))
        return response.get("token").asString
    }

    /**
     * Scrobbles [tracks] as one listening session ending now.
     *
     * We do not know real track durations (the Discogs collection payload carries none), so each
     * track is assumed to be [ASSUMED_TRACK_SECONDS] long and the session is backdated
     * accordingly. Returns the number of scrobbles Last.fm accepted across all batches.
     *
     * [album] is what lets Last.fm file the scrobbles under the right release instead of guessing
     * from the track title alone — without it they never reach the user's album statistics. A blank
     * album is left out entirely rather than sent empty.
     *
     * Tracks with an artist of their own (compilations, mixes) go out under that artist. They also
     * carry the album artist, otherwise Last.fm would split the record into one album per artist.
     */
    suspend fun scrobble(artist: String, album: String?, tracks: List<ScrobbleTrack>, sessionKey: String): Int {
        if (tracks.isEmpty()) return 0
        val now = System.currentTimeMillis() / 1000L
        var accepted = 0
        val albumArtist = if (artist == DISCOGS_VARIOUS) LASTFM_VARIOUS else artist
        // track.scrobble accepts at most MAX_BATCH items per call.
        tracks.chunked(MAX_BATCH).forEachIndexed { chunkIndex, chunk ->
            val offset = chunkIndex * MAX_BATCH
            val params = LinkedHashMap<String, String>()
            params["method"] = "track.scrobble"
            chunk.forEachIndexed { index, track ->
                params["artist[$index]"] = track.artist ?: artist
                params["track[$index]"] = track.title
                if (track.artist != null) params["albumArtist[$index]"] = albumArtist
                album?.takeIf { it.isNotBlank() }?.let { params["album[$index]"] = it }
                val playOrder = tracks.size - (offset + index)
                params["timestamp[$index]"] = (now - playOrder.toLong() * ASSUMED_TRACK_SECONDS).toString()
            }
            params["sk"] = sessionKey

            val response = api.call(signed(*params.entries.map { it.key to it.value }.toTypedArray()))
            accepted += response.getAsJsonObject("scrobbles")
                ?.getAsJsonObject("@attr")
                ?.get("accepted")
                ?.asInt ?: 0
        }
        return accepted
    }

    private fun signed(vararg pairs: Pair<String, String>): Map<String, String> {
        val params = LinkedHashMap<String, String>()
        pairs.forEach { (k, v) -> params[k] = v }
        params["api_key"] = apiKey
        params["format"] = "json"
        val signatureBase = params.filterKeys { it != "format" }.toSortedMap()
            .entries.joinToString(separator = "") { "${it.key}${it.value}" } + secret
        params["api_sig"] = md5(signatureBase)
        return params
    }

    private fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { "%02x".format(it) }
    }

    private companion object {
        const val MAX_BATCH = 50

        // The two services name the artist of a compilation differently.
        const val DISCOGS_VARIOUS = "Various"
        const val LASTFM_VARIOUS = "Various Artists"
        const val ASSUMED_TRACK_SECONDS = 240L
    }
}
