package dev.lsy.vinylscrobbler.data.remote.lastfm

import retrofit2.HttpException

/** Last.fm's error code and message, as far as a failed call carried them. */
internal data class LastFmFailure(val code: Int?, val message: String?)

private val ERROR_CODE = Regex("\"error\"\\s*:\\s*(\\d+)")
private val ERROR_MESSAGE = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"")

/**
 * Parses the Last.fm error out of a failed call in one pass. Retrofit buffers an error body into
 * an okio Buffer that reading consumes, so a second `errorBody().string()` returns an empty string —
 * code and message must come from the same read.
 */
internal fun Throwable.lastFmFailure(): LastFmFailure {
    val http = this as? HttpException ?: return LastFmFailure(code = null, message = null)
    val body = runCatching { http.response()?.errorBody()?.string() }.getOrNull().orEmpty()
    return LastFmFailure(
        code = ERROR_CODE.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull(),
        message = ERROR_MESSAGE.find(body)?.groupValues?.getOrNull(1),
    )
}
