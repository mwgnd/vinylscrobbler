package dev.lsy.vinylscrobbler.data.remote.discogs

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Identifies the app instead of a user, which is all Discogs asks for searching. The key belongs in
 * the header: as a query parameter it would end up in every log that records URLs.
 */
class DiscogsKeyInterceptor(consumerKey: String, consumerSecret: String) : Interceptor {

    private val authorization = "Discogs key=$consumerKey, secret=$consumerSecret"

    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(
        chain.request().newBuilder()
            .header("Authorization", authorization)
            .header("User-Agent", "VinylScrobbler/1.0")
            .build(),
    )
}
