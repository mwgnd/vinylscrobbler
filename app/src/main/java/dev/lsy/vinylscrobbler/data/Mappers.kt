package dev.lsy.vinylscrobbler.data

import dev.lsy.vinylscrobbler.data.db.RecordEntity
import dev.lsy.vinylscrobbler.data.db.TrackEntity
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsCollectionItem
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsRelease
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsTrack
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
    // Safety net: rows written before normalization moved to toEntities still carry the suffix.
    val recordArtist = artist.stripDiscogsDisambiguator()
    val sides = tracks
        .sortedBy { it.sortIndex }
        .groupBy { it.sideName }
        .map { (name, ts) -> Side(name, ts.map { t -> Track(t.position, t.title, t.artist?.takeIf { it != recordArtist }) }) }
        .sortedBy { it.name }
    return Record(
        id = id,
        title = title,
        artist = recordArtist,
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
                    artist = t.artist,
                )
            }
        }
    }
    return records to tracks
}

/** Null for the stand-in images Discogs sends when a record has no cover. */
internal fun String?.usableCover(): String? = this?.takeIf { url ->
    url.isNotBlank() && NO_COVER.none { url.contains(it, ignoreCase = true) }
}

private val NO_COVER = listOf("placeholder", "spacer.gif")

/** An album or pressing with its tracklist, as opened from the search. */
fun DiscogsRelease.toRecord(): Record = RecordEntity(
    id = id,
    title = title,
    artist = artists.firstOrNull()?.name.orEmpty(),
    coverUrl = images.firstOrNull()?.uri.usableCover(),
    catalogNumber = null,
    format = null,
    coverStyle = 0,
).toDomain(toTrackEntities(id))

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
    return Record(
        id = id,
        title = info.title,
        artist = artist,
        coverUrl = info.coverImage.usableCover(),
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

private const val TYPE_INDEX = "index"

private val PART_POSITIONS = listOf(
    Regex("""^([A-Z]+\d*)(?:\.\w+|\s.+|[a-z])$"""), // A1.1, A.I, A2 Part I, B1a
    Regex("""^([A-Z]+\d+)-\w+$"""), // D2-1, but not A-1, which is a track of its own
    Regex("""^(\d+)(?:\.\w+|[a-z])$"""), // 1.1, 1a, but not 1-03, which is disc and track
)

/** Position a part shares with its siblings: "A1.1" and "A1.2" both sit on "A1". */
internal fun groupPosition(position: String): String =
    PART_POSITIONS.firstNotNullOfOrNull { it.find(position)?.groupValues?.get(1) } ?: position

/**
 * Discogs files multi-part pieces as an "index" entry whose parts hold the positions. Parts that
 * share one position are a single track on the record ("Shine On You Crazy Diamond", A1.1 to A1.5).
 * Parts with positions of their own, like the movements of a symphony, are tracks in their own right.
 */
internal fun List<DiscogsTrack>.flattenGroups(): List<DiscogsTrack> = flatMap { entry ->
    if (entry.type != TYPE_INDEX) return@flatMap listOf(entry)
    if (!entry.position.isNullOrBlank()) return@flatMap listOf(entry.copy(type = null))
    val parts = entry.subTracks.orEmpty().filter { !it.position.isNullOrBlank() && !it.title.isNullOrBlank() }
    val positions = parts.map { groupPosition(it.position!!.trim()) }.distinct()
    when (positions.size) {
        0 -> emptyList()
        1 -> listOf(entry.copy(position = positions.single(), type = null))
        else -> parts.map { part ->
            part.copy(title = "${entry.title}: ${part.title}", artists = part.artists ?: entry.artists)
        }
    }
}

fun DiscogsRelease.toTrackEntities(recordId: Long): List<TrackEntity> {
    var sort = 0
    return tracklist
        .flattenGroups()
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
                    artist = t.artists?.firstOrNull()?.name?.stripDiscogsDisambiguator()?.takeIf { it.isNotBlank() },
                )
            }
        }
}
