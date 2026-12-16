package dev.lsy.vinylscrobbler.data

import dev.lsy.vinylscrobbler.data.db.RecordEntity
import dev.lsy.vinylscrobbler.data.db.TrackEntity
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsCollectionItem
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsRelease
import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.domain.model.Side
import dev.lsy.vinylscrobbler.domain.model.Track

// Discogs appends a small numeric suffix to disambiguate same-named artists ("Anne (43)").
private val DISCOGS_DISAMBIGUATOR = Regex("""\s*\(\d{1,4}\)\s*$""")

internal fun String.stripDiscogsDisambiguator(): String {
    val stripped = replace(DISCOGS_DISAMBIGUATOR, "").trim()
    return stripped.ifBlank { trim() }
}

fun RecordEntity.toDomain(tracks: List<TrackEntity>): Record {
    val sides = tracks
        .sortedBy { it.sortIndex }
        .groupBy { it.sideName }
        .map { (name, ts) -> Side(name, ts.map { Track(it.position, it.title) }) }
        .sortedBy { it.name }
    return Record(
        id = id,
        title = title,
        // Safety net: rows written before normalization moved to toEntities still carry the suffix.
        artist = artist.stripDiscogsDisambiguator(),
        coverUrl = coverUrl,
        catalogNumber = catalogNumber,
        format = format,
        sides = sides,
        coverStyle = coverStyle,
    )
}

fun List<Record>.toEntities(): Pair<List<RecordEntity>, List<TrackEntity>> {
    val records = map { r ->
        RecordEntity(
            r.id,
            r.title,
            r.artist.stripDiscogsDisambiguator(),
            r.coverUrl,
            r.catalogNumber,
            r.format,
            r.coverStyle,
        )
    }
    var sort = 0
    val tracks = flatMap { r ->
        r.sides.flatMap { side ->
            side.tracks.map { t ->
                TrackEntity(
                    recordId = r.id,
                    sideName = side.name,
                    position = t.position,
                    title = t.title,
                    sortIndex = sort++,
                )
            }
        }
    }
    return records to tracks
}

fun DiscogsCollectionItem.toRecord(): Record {
    val info = basicInformation
    val artist = info.artists.firstOrNull()?.name.orEmpty()
    val label = info.labels.firstOrNull()
    val catalog = when {
        label?.name != null && !label.catno.isNullOrBlank() -> "${label.name} · ${label.catno}"
        label?.name != null -> label.name
        else -> null
    }
    val format = info.formats.firstOrNull()?.let { f ->
        if (f.descriptions.isNotEmpty()) f.descriptions.joinToString(" · ") else f.name
    }
    val cover = info.coverImage?.takeIf { it.isNotBlank() && !it.contains("placeholder", ignoreCase = true) }
    return Record(
        id = id,
        title = info.title,
        artist = artist,
        coverUrl = cover,
        catalogNumber = catalog,
        format = format,
        sides = emptyList(),
        coverStyle = 0,
    )
}

/**
 * Side a Discogs position belongs to: the leading letter of vinyl positions ("A1", "B2"). Plain
 * numbered tracklists ("1" … "12") carry no side, so they share one unnamed side — grouping them by
 * their first character would put "10" and "11" next to "1" and give every other track its own side.
 */
internal fun sideOf(position: String): String {
    val first = position.trim().first()
    return if (first.isLetter()) first.uppercaseChar().toString() else NO_SIDE
}

/** Side name of tracks that are not split into vinyl sides. */
const val NO_SIDE = ""

fun DiscogsRelease.toTrackEntities(recordId: Long): List<TrackEntity> {
    var sort = 0
    return tracklist
        .filter { it.type == null || it.type == "track" }
        .filter { !it.position.isNullOrBlank() && !it.title.isNullOrBlank() }
        .groupBy { sideOf(it.position!!) }
        .toSortedMap()
        .flatMap { (letter, tracks) ->
            tracks.map { t ->
                TrackEntity(
                    recordId = recordId,
                    // Bare side letter — the "SEITE"/"SIDE" label is added when rendering.
                    sideName = letter,
                    position = t.position!!.trim(),
                    title = t.title!!.trim(),
                    sortIndex = sort++,
                )
            }
        }
}
