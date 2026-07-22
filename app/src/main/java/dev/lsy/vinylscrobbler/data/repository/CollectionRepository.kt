package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.data.demo.DemoData
import dev.lsy.vinylscrobbler.data.db.CollectionDao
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout

class CollectionRepository(
    private val dao: CollectionDao,
    private val discogs: DiscogsApi?,
    private val settings: SettingsStore,
) {

    fun observeCollection(): Flow<List<Record>> =
        combine(dao.observeRecords(), dao.observeTracks()) { records, tracks ->
            val byRecord = tracks.groupBy { it.recordId }
            records.map { it.toDomain(byRecord[it.id].orEmpty()) }
        }

    suspend fun recordCount(): Int = dao.count()

    suspend fun getRecord(id: Long): Record? {
        val entity = dao.recordById(id) ?: return null
        var tracks = dao.tracksFor(id)
        val api = discogs
        if (tracks.isEmpty() && api != null) {
            val release = runCatching { api.release(entity.id) }.getOrNull()
            if (release != null) {
                tracks = release.toTrackEntities(entity.id)
                if (tracks.isNotEmpty()) dao.insertTracks(tracks)
            }
        }
        return entity.toDomain(tracks)
    }

    suspend fun refresh(): Result<Int> {
        val result = runCatching {
            val records = if (discogs != null) fetchFromDiscogs() else DemoData.records()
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
        val username = withTimeout(15000) { settings.discogsAccount.first() }?.username
            ?: api.identity().username
        val items = mutableListOf<DiscogsCollectionItem>()
        var page = 1
        var pages = 1
        do {
            val response = api.collection(username = username, perPage = 50, page = page)
            items += response.releases
            pages = response.pagination?.pages ?: 1
            page += 1
        } while (page <= pages)
        return items.map { it.toRecord() }
    }
}
