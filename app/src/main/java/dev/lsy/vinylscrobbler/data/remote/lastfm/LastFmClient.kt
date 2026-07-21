package dev.lsy.vinylscrobbler.data.remote.lastfm

import java.security.MessageDigest

data class LastFmSession(val username: String, val sessionKey: String)

data class LastFmUser(val username: String, val playcount: Int)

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

    suspend fun userInfo(user: String): LastFmUser {
        val response = api.call(
            mapOf(
                "method" to "user.getInfo",
                "user" to user,
                "api_key" to apiKey,
                "format" to "json",
            )
        )
        val u = response.getAsJsonObject("user")
        return LastFmUser(
            username = u.get("name").asString,
            playcount = u.get("playcount").asString.toIntOrNull() ?: 0,
        )
    }

    suspend fun scrobble(artist: String, tracks: List<String>, sessionKey: String): Int {
        val now = System.currentTimeMillis() / 1000L
        val params = LinkedHashMap<String, String>()
        params["method"] = "track.scrobble"
        tracks.forEachIndexed { index, title ->
            params["artist[$index]"] = artist
            params["track[$index]"] = title
            params["timestamp[$index]"] = (now - (tracks.size - index).toLong() * 240L).toString()
        }
        params["sk"] = sessionKey

        val response = api.call(signed(*params.entries.map { it.key to it.value }.toTypedArray()))
        return response.getAsJsonObject("scrobbles")
            ?.getAsJsonObject("@attr")
            ?.get("accepted")
            ?.asInt ?: 0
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
}
