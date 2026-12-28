package dev.lsy.vinylscrobbler.domain.model

data class Record(
    val id: Long,
    val title: String,
    val artist: String,
    val coverUrl: String?,
    val catalogNumber: String?,
    val format: String?,
    val sides: List<Side>,
    val coverStyle: Int = 0,
) {
    val trackCount: Int get() = sides.sumOf { it.tracks.size }
    val allTracks: List<Track> get() = sides.flatMap { it.tracks }
}

data class Side(
    val name: String,
    val tracks: List<Track>,
)

data class Track(
    val position: String,
    val title: String,
    /** Set only when it differs from the record's artist, as on compilations. */
    val artist: String? = null,
)

data class Scrobble(
    val artist: String,
    val track: String,
    val timestamp: Long,
)
