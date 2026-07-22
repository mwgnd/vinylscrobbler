package dev.lsy.vinylscrobbler.data

import dev.lsy.vinylscrobbler.data.db.RecordEntity
import dev.lsy.vinylscrobbler.data.db.TrackEntity
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsCollectionItem
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsRelease
import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.domain.model.Side
import dev.lsy.vinylscrobbler.domain.model.Track

internal fun String.stripDiscogsDisambiguator(): String =
    replace(Regex("\\s*\\(\\d+\\)\\s*$"), "").trim()

fun RecordEntity.toDomain(tracks: List<TrackEntity>): Record {
    val sides = tracks
        .sortedBy { it.sortIndex }
        .groupBy { it.sideName }
        .map { (name, ts) -> Side(name, ts.map { Track(it.position, it.title) }) }
        .sortedBy { it.name }
    return Record(
        id = id,
        title = title,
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
        RecordEntity(r.id, r.title, r.artist, r.coverUrl, r.catalogNumber, r.format, r.coverStyle)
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
    val artist = info.artists.firstOrNull()?.name.orEmpty().stripDiscogsDisambiguator()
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

fun DiscogsRelease.toTrackEntities(recordId: Long): List<TrackEntity> {
    var sort = 0
    return tracklist
        .filter { it.type == null || it.type == "track" }
        .filter { !it.position.isNullOrBlank() && !it.title.isNullOrBlank() }
        .groupBy { it.position!!.trim().first().uppercaseChar().toString() }
        .toSortedMap()
        .flatMap { (letter, tracks) ->
            tracks.map { t ->
                TrackEntity(
                    recordId = recordId,
                    sideName = "SEITE $letter",
                    position = t.position!!.trim(),
                    title = t.title!!.trim(),
                    sortIndex = sort++,
                )
            }
        }
}
