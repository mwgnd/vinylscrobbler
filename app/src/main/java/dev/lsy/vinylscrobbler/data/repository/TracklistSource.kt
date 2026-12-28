package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.domain.model.HitKind
import dev.lsy.vinylscrobbler.domain.model.Record
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Where an open tracklist comes from. The screen is the same for the collection and the search. */
interface TracklistSource {
    suspend fun load(): Result<Record>

    /** Turns false once the record is deleted, so nothing can be scrobbled from it any more. */
    val available: Flow<Boolean>

    val discogsUrl: String
}

class CollectionTracklistSource(
    private val recordId: Long,
    private val collection: CollectionRepository,
) : TracklistSource {

    override suspend fun load(): Result<Record> =
        collection.getRecord(recordId)?.let { Result.success(it) }
            ?: Result.failure(NoSuchElementException("record $recordId"))

    override val available: Flow<Boolean> = collection.observeRecordExists(recordId)

    override val discogsUrl: String = "https://www.discogs.com/release/$recordId"
}

class SearchTracklistSource(
    private val kind: HitKind,
    private val id: Long,
    private val search: RecordSearch,
) : TracklistSource {

    override suspend fun load(): Result<Record> = search.record(kind, id)

    override val available: Flow<Boolean> = flowOf(true)

    override val discogsUrl: String = when (kind) {
        HitKind.ALBUM -> "https://www.discogs.com/master/$id"
        HitKind.PRESSING -> "https://www.discogs.com/release/$id"
    }
}
