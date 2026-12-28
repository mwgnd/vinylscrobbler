package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.data.demo.DemoData
import dev.lsy.vinylscrobbler.data.db.CollectionDao
import dev.lsy.vinylscrobbler.data.db.TrackEntity
import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsApi
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsCollectionItem
import dev.lsy.vinylscrobbler.data.toDomain
import dev.lsy.vinylscrobbler.data.toEntities
import dev.lsy.vinylscrobbler.data.toRecord
import dev.lsy.vinylscrobbler.data.toTrackEntities
import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.data.log.ActivityLog
import dev.lsy.vinylscrobbler.i18n.CurrentLang
import dev.lsy.vinylscrobbler.i18n.pick
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import retrofit2.HttpException
import kotlin.coroutines.cancellation.CancellationException

class CollectionRepository(
    private val dao: CollectionDao,
    private val discogs: DiscogsApi?,
    private val settings: SettingsStore,
) {

    /**
     * Record-level only — the collection list never renders tracks, and joining in the whole
     * tracks table would reload every row on each change. Tracklists come from [getRecord].
     */
    fun observeCollection(): Flow<List<Record>> =
        dao.observeRecords().map { records -> records.map { it.toDomain(emptyList()) } }

    suspend fun recordCount(): Int = dao.count()

    /** Drops every cached record — used when leaving the demo so no sample data survives. */
    suspend fun clear() = dao.replaceAll(emptyList(), emptyList())

    /**
     * Whether a record is still in the cache. An open tracklist has to know when its record
     * disappears underneath it — leaving the demo deletes every sample record while one of them
     * may still be on screen.
     */
    fun observeRecordExists(id: Long): Flow<Boolean> =
        dao.observeRecords().map { records -> records.any { it.id == id } }

    /**
     * True when the collection should come from [DemoData]: either the build has no Discogs key
     * at all, or the user chose to look around without connecting an account.
     */
    private suspend fun useDemoData(): Boolean = discogs == null || settings.demoMode.first()

    suspend fun getRecord(id: Long): Record? {
        val entity = dao.recordById(id) ?: return null
        val api = discogs
        val tracks = loadTracks(
            cached = dao.tracksFor(id),
            canFetch = api != null && !useDemoData(),
            fetch = { api?.release(id)?.toTrackEntities(id).orEmpty() },
            store = { dao.replaceTracks(id, it) },
        )
        return entity.toDomain(tracks)
    }

    suspend fun refresh(): Result<Int> {
        val result = runCatching {
            val records = if (useDemoData()) DemoData.records() else fetchFromDiscogs()
            val (recordEntities, trackEntities) = records.toEntities()
            dao.replaceAll(recordEntities, trackEntities)
            settings.setDiscogsRecordCount(records.size)
            settings.setLastSync(System.currentTimeMillis())
            records.size
        }
        result.onSuccess { n ->
            ActivityLog.info("Sync", pick(CurrentLang.value, "$n Platten synchronisiert", "$n records synced"))
        }.onFailure { t ->
            ActivityLog.error("Sync", pick(CurrentLang.value, "Sync fehlgeschlagen: ${t.message}", "Sync failed: ${t.message}"))
        }
        return result
    }

    private suspend fun fetchFromDiscogs(): List<Record> {
        val api = discogs ?: return DemoData.records()
        val username = settings.discogsAccount.first()?.username ?: api.identity().username
        val items = mutableListOf<DiscogsCollectionItem>()
        var page = 1
        var pages = 1
        do {
            val response = withRateLimitRetry {
                api.collection(username = username, perPage = PER_PAGE, page = page)
            }
            items += response.releases
            pages = response.pagination?.pages ?: 1
            page += 1
        } while (page <= pages)
        return items.map { it.toRecord() }
    }

    /**
     * Discogs allows 60 authenticated requests per minute and answers 429 beyond that. A large
     * collection is many pages back to back, so back off and retry rather than failing the sync.
     */
    private suspend fun <T> withRateLimitRetry(block: suspend () -> T): T {
        var attempt = 0
        while (true) {
            try {
                return block()
            } catch (e: HttpException) {
                if (e.code() != 429 || attempt >= MAX_RATE_LIMIT_RETRIES) throw e
                delay(RATE_LIMIT_BACKOFF_MILLIS * (attempt + 1))
                attempt += 1
            }
        }
    }

    private companion object {
        const val PER_PAGE = 100
        const val MAX_RATE_LIMIT_RETRIES = 4
        const val RATE_LIMIT_BACKOFF_MILLIS = 2000L
    }
}

/**
 * The tracklist to show: [cached] as long as it is complete, otherwise a fresh one from [fetch],
 * which is then handed to [store]. When fetching fails or yields nothing, an outdated list is still
 * better than an empty screen, so [cached] stays. The same goes for a slow connection: with a list
 * to fall back on, the user waits [REFRESH_PATIENCE_MS] at most and gets the fresh one next time.
 */
internal suspend fun loadTracks(
    cached: List<TrackEntity>,
    canFetch: Boolean,
    fetch: suspend () -> List<TrackEntity>,
    store: suspend (List<TrackEntity>) -> Unit,
): List<TrackEntity> {
    if (!canFetch || (cached.isNotEmpty() && cached.none { it.outdated })) return cached
    val fresh = try {
        if (cached.isEmpty()) fetch() else withTimeoutOrNull(REFRESH_PATIENCE_MS) { fetch() }.orEmpty()
    } catch (c: CancellationException) {
        throw c
    } catch (_: Exception) {
        emptyList()
    }
    if (fresh.isEmpty()) return cached
    store(fresh)
    return fresh
}

private const val REFRESH_PATIENCE_MS = 3_000L
