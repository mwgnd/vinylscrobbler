package dev.lsy.vinylscrobbler.data.remote.discogs

import dev.lsy.vinylscrobbler.data.auth.AuthScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLDecoder

class DiscogsOAuthClient(
    private val http: OkHttpClient,
    private val consumerKey: String,
    private val consumerSecret: String,
) {

    suspend fun requestToken(): Pair<String, String> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://api.discogs.com/oauth/request_token")
            .header("User-Agent", "VinylScrobbler/1.0")
            .get()
            .build()
        val signed = signOAuth1(
            request = request,
            consumerKey = consumerKey,
            consumerSecret = consumerSecret,
            extraOAuth = mapOf("oauth_callback" to AuthScheme.callbackUrl()),
        )
        executeAndParse(signed, "request_token")
    }

    suspend fun accessToken(requestToken: String, requestSecret: String, verifier: String): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("https://api.discogs.com/oauth/access_token")
                .header("User-Agent", "VinylScrobbler/1.0")
                .get()
                .build()
            val signed = signOAuth1(
                request = request,
                consumerKey = consumerKey,
                consumerSecret = consumerSecret,
                token = requestToken,
                tokenSecret = requestSecret,
                extraOAuth = mapOf("oauth_verifier" to verifier),
            )
            executeAndParse(signed, "access_token")
        }

    private fun executeAndParse(request: Request, step: String): Pair<String, String> {
        val response = http.newCall(request).execute()
        val body = response.use { it.body?.string().orEmpty() }
        if (!response.isSuccessful) error("Discogs $step ${response.code}: $body")
        val params = parseForm(body)
        val token = params["oauth_token"] ?: error("Discogs $step: kein oauth_token")
        val secret = params["oauth_token_secret"] ?: error("Discogs $step: kein oauth_token_secret")
        return token to secret
    }

    private fun parseForm(body: String): Map<String, String> =
        body.split("&").mapNotNull { pair ->
            val parts = pair.split("=", limit = 2)
            if (parts.size == 2) URLDecoder.decode(parts[0], "UTF-8") to URLDecoder.decode(parts[1], "UTF-8") else null
        }.toMap()
}
