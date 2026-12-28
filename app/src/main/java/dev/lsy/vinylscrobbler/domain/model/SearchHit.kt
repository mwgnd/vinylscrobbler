package dev.lsy.vinylscrobbler.domain.model

/** What a hit opens on Discogs: an album as a whole ("master") or one pressing of it ("release"). */
enum class HitKind { ALBUM, PRESSING }

data class SearchHit(
    val kind: HitKind,
    val id: Long,
    val title: String,
    val artist: String,
    val coverUrl: String?,
    /** The album a pressing belongs to, or null when Discogs files it without one. */
    val albumId: Long? = null,
) {
    /**
     * Equal for everything that is the same record to the user: an album and each of its pressings.
     * Albums and pressings are numbered independently, so an id alone would mix them up.
     */
    val key: String
        get() = when {
            kind == HitKind.ALBUM -> "album-$id"
            albumId != null -> "album-$albumId"
            else -> "release-$id"
        }
}
