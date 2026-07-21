package dev.lsy.vinylscrobbler.data.remote.discogs

import android.util.Base64
import okhttp3.Interceptor
import okhttp3.Response
import java.net.URLEncoder
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class OAuth1Interceptor(
    private val consumerKey: String,
    private val consumerSecret: String,
    private val tokenProvider: () -> Pair<String, String>?,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenProvider()

        val oauthParams = linkedMapOf(
            "oauth_consumer_key" to consumerKey,
            "oauth_nonce" to System.nanoTime().toString(),
            "oauth_signature_method" to "HMAC-SHA1",
            "oauth_timestamp" to (System.currentTimeMillis() / 1000L).toString(),
            "oauth_version" to "1.0",
        )
        if (token != null) oauthParams["oauth_token"] = token.first

        val baseUrl = original.url.newBuilder().query(null).build().toString()

        val allParams = LinkedHashMap<String, String>()
        for (name in original.url.queryParameterNames) {
            original.url.queryParameter(name)?.let { allParams[name] = it }
        }
        allParams.putAll(oauthParams)

        val paramString = allParams.toSortedMap()
            .entries.joinToString("&") { "${encode(it.key)}=${encode(it.value)}" }
        val baseString = "${original.method}&${encode(baseUrl)}&${encode(paramString)}"
        val signingKey = "${encode(consumerSecret)}&${encode(token?.second.orEmpty())}"

        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(signingKey.toByteArray(Charsets.UTF_8), "HmacSHA1"))
        val signature = Base64.encodeToString(mac.doFinal(baseString.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        oauthParams["oauth_signature"] = signature

        val header = oauthParams.entries.joinToString(", ") { "${encode(it.key)}=\"${encode(it.value)}\"" }
        val signed = original.newBuilder()
            .header("Authorization", "OAuth $header")
            .header("User-Agent", "VinylScrobbler/1.0")
            .build()
        return chain.proceed(signed)
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8")
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")
}
