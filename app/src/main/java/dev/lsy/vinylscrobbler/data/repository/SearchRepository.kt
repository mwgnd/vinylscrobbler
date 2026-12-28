package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.data.demo.DemoData
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsSearchApi
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsSearchResult
import dev.lsy.vinylscrobbler.data.search.normalizeForSearch
import dev.lsy.vinylscrobbler.data.search.rankHits
import dev.lsy.vinylscrobbler.data.search.splitSearchTitle
import dev.lsy.vinylscrobbler.data.toRecord
import dev.lsy.vinylscrobbler.data.usableCover
import dev.lsy.vinylscrobbler.domain.model.HitKind
import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.domain.model.SearchHit
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.util.Collections
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

enum class SearchFailure { RATE_LIMIT, OTHER }

class SearchException(val failure: SearchFailure, cause: Throwable) : Exception(cause)

/** [complete] means Discogs has nothing beyond [hits], so asking for more would be wasted. */
data class FoundRecords(val hits: List<SearchHit>, val complete: Boolean)

interface RecordSearch {
    /**
     * Records on vinyl, best match first, with all pressings of an album folded into one hit.
     *
     * Searching albums directly looks simpler, but Discogs only lists those whose main release is
     * vinyl. That hides "Back To Black", "Is This It" and about every second album since the CD.
     */
    suspend fun records(query: String): Result<FoundRecords>

    /**
     * Further albums, for when [records] is not complete: a hundred pressings of "Kind Of Blue"
     * leave no room for anything else.
     */
    suspend fun moreAlbums(query: String): Result<List<SearchHit>>

    suspend fun record(kind: HitKind, id: Long): Result<Record>
}

/**
 * Searches Discogs with the key of the app. Its 60 requests per minute are shared by everyone using
 * the app, so recent answers are kept in memory and a full limit is given a moment before it is
 * reported. Without API keys ([api] is null) the demo records are searched instead.
 */
class SearchRepository(private val api: DiscogsSearchApi?) : RecordSearch {

    private val searches = recent<String, FoundRecords>()
    private val albums = recent<String, List<SearchHit>>()
    private val records = recent<Pair<HitKind, Long>, Record>()

    override suspend fun records(query: String): Result<FoundRecords> {
        val api = api ?: return Result.success(FoundRecords(demoHits(query), complete = true))
        return remembered(searches, query.asKey()) {
            val pressings = api.search(query.trim(), type = "release", perPage = PRESSINGS_PER_SEARCH).results
            FoundRecords(
                hits = rankHits(query, pressings.map { it.toHit(HitKind.PRESSING) }.distinctBy(SearchHit::key)),
                complete = pressings.size < PRESSINGS_PER_SEARCH,
            )
        }
    }

    override suspend fun moreAlbums(query: String): Result<List<SearchHit>> {
        val api = api ?: return Result.success(emptyList())
        return remembered(albums, query.asKey()) {
            val found = api.search(query.trim(), type = "master", perPage = ALBUMS_PER_SEARCH).results
            rankHits(query, found.map { it.toHit(HitKind.ALBUM) })
        }
    }

    override suspend fun record(kind: HitKind, id: Long): Result<Record> {
        val api = api ?: return DemoData.records().find { it.id == id }
            ?.let { Result.success(it) }
            ?: Result.failure(SearchException(SearchFailure.OTHER, NoSuchElementException("demo record $id")))
        return remembered(records, kind to id) {
            when (kind) {
                HitKind.ALBUM -> api.master(id)
                HitKind.PRESSING -> api.release(id)
            }.toRecord()
        }
    }

    private fun String.asKey() = trim().lowercase(Locale.ROOT)

    private suspend fun <K : Any, V : Any> remembered(memory: MutableMap<K, V>, key: K, load: suspend () -> V): Result<V> {
        memory[key]?.let { return Result.success(it) }
        return try {
            Result.success(retryingOnce(load).also { memory[key] = it })
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Result.failure(SearchException(if (e.isRateLimit()) SearchFailure.RATE_LIMIT else SearchFailure.OTHER, e))
        }
    }

    private suspend fun <T> retryingOnce(load: suspend () -> T): T = try {
        load()
    } catch (e: HttpException) {
        if (!e.isRateLimit()) throw e
        delay(RETRY_DELAY_MS)
        load()
    }

    private fun Exception.isRateLimit() = this is HttpException && code() == 429

    private fun DiscogsSearchResult.toHit(kind: HitKind): SearchHit {
        val (artist, name) = splitSearchTitle(title)
        val albumId = masterId?.takeIf { kind == HitKind.PRESSING && it != 0L }
        return SearchHit(kind, id, title = name, artist = artist, coverUrl = coverImage.usableCover(), albumId = albumId)
    }

    private fun demoHits(query: String): List<SearchHit> {
        val words = normalizeForSearch(query).split(" ")
        return DemoData.records()
            .filter { record -> normalizeForSearch("${record.artist} ${record.title}").let { text -> words.all { it in text } } }
            .map { SearchHit(HitKind.ALBUM, it.id, it.title, it.artist, coverUrl = null) }
    }

    private companion object {
        const val ALBUMS_PER_SEARCH = 50
        const val PRESSINGS_PER_SEARCH = 100
        const val RETRY_DELAY_MS = 5_000L
        const val REMEMBERED = 30

        /** Keeps the [REMEMBERED] entries used last, until the app is closed. */
        fun <K, V> recent(): MutableMap<K, V> = Collections.synchronizedMap(
            object : LinkedHashMap<K, V>(16, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>) = size > REMEMBERED
            },
        )
    }
}
