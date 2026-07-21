package dev.lsy.vinylscrobbler.domain.model

data class DiscogsAccount(
    val username: String,
    val recordCount: Int,
)

data class LastFmAccount(
    val username: String,
    val scrobbleCount: Int,
)
