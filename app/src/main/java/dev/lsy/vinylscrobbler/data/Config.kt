package dev.lsy.vinylscrobbler.data

import dev.lsy.vinylscrobbler.BuildConfig

object Config {
    val discogsConsumerKey: String = BuildConfig.DISCOGS_CONSUMER_KEY
    val discogsConsumerSecret: String = BuildConfig.DISCOGS_CONSUMER_SECRET
    val lastFmApiKey: String = BuildConfig.LASTFM_API_KEY
    val lastFmApiSecret: String = BuildConfig.LASTFM_API_SECRET

    val hasDiscogsKeys: Boolean = discogsConsumerKey.isNotBlank() && discogsConsumerSecret.isNotBlank()
    val hasLastFmKeys: Boolean = lastFmApiKey.isNotBlank() && lastFmApiSecret.isNotBlank()

    val statsUrl: String = BuildConfig.STATS_URL
    val statsToken: String = BuildConfig.STATS_TOKEN

    const val KOFI_URL = "https://ko-fi.com/vinyl_scrobbler/tip"
    const val GITHUB_URL = "https://github.com/mwgnd/vinylscrobbler"
    const val PRIVACY_URL = "https://mwgnd.github.io/vinylscrobbler/privacy.html"
}
