package dev.lsy.vinylscrobbler.data.remote.discogs

import android.util.Base64
import okhttp3.Request
import java.net.URLEncoder
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

internal fun signOAuth1(
    request: Request,
    consumerKey: String,
    consumerSecret: String,
    token: String? = null,
    tokenSecret: String? = null,
    extraOAuth: Map<String, String> = emptyMap(),
): Request {
    val oauthParams = linkedMapOf(
        "oauth_consumer_key" to consumerKey,
        "oauth_nonce" to System.nanoTime().toString(),
        "oauth_signature_method" to "HMAC-SHA1",
        "oauth_timestamp" to (System.currentTimeMillis() / 1000L).toString(),
        "oauth_version" to "1.0",
    )
    if (token != null) oauthParams["oauth_token"] = token
    oauthParams.putAll(extraOAuth)

    val baseUrl = request.url.newBuilder().query(null).build().toString()

    val allParams = LinkedHashMap<String, String>()
    for (name in request.url.queryParameterNames) {
        request.url.queryParameter(name)?.let { allParams[name] = it }
    }
    allParams.putAll(oauthParams)

    val paramString = allParams.toSortedMap()
        .entries.joinToString("&") { "${oauthEncode(it.key)}=${oauthEncode(it.value)}" }
    val baseString = "${request.method}&${oauthEncode(baseUrl)}&${oauthEncode(paramString)}"
    val signingKey = "${oauthEncode(consumerSecret)}&${oauthEncode(tokenSecret.orEmpty())}"

    val mac = Mac.getInstance("HmacSHA1")
    mac.init(SecretKeySpec(signingKey.toByteArray(Charsets.UTF_8), "HmacSHA1"))
    val signature = Base64.encodeToString(mac.doFinal(baseString.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    oauthParams["oauth_signature"] = signature

    val header = oauthParams.entries.joinToString(", ") { "${oauthEncode(it.key)}=\"${oauthEncode(it.value)}\"" }
    return request.newBuilder().header("Authorization", "OAuth $header").build()
}

internal fun oauthEncode(value: String): String =
    URLEncoder.encode(value, "UTF-8")
        .replace("+", "%20")
        .replace("*", "%2A")
        .replace("%7E", "~")
