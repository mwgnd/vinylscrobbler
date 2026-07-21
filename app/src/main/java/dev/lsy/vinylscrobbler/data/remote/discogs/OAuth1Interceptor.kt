package dev.lsy.vinylscrobbler.data.remote.discogs

import okhttp3.Interceptor
import okhttp3.Response

class OAuth1Interceptor(
    private val consumerKey: String,
    private val consumerSecret: String,
    private val tokenProvider: () -> Pair<String, String>?,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val signed = signOAuth1(
            request = chain.request(),
            consumerKey = consumerKey,
            consumerSecret = consumerSecret,
            token = token?.first,
            tokenSecret = token?.second,
        ).newBuilder()
            .header("User-Agent", "VinylScrobbler/1.0")
            .build()
        return chain.proceed(signed)
    }
}
