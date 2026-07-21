package dev.lsy.vinylscrobbler.data.auth

object AuthScheme {
    const val SCHEME = "vinylscrobbler"
    const val HOST = "oauth"
    const val DISCOGS_PATH = "/discogs"

    fun callbackUrl(): String = "$SCHEME://$HOST$DISCOGS_PATH"
}
