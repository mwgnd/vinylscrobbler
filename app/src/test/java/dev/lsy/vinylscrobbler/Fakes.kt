package dev.lsy.vinylscrobbler

import android.content.ContextWrapper
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import dev.lsy.vinylscrobbler.data.db.CollectionDao
import dev.lsy.vinylscrobbler.data.db.RecordEntity
import dev.lsy.vinylscrobbler.data.db.ScrobbleDao
import dev.lsy.vinylscrobbler.data.db.ScrobbleEntity
import dev.lsy.vinylscrobbler.data.db.TrackEntity
import dev.lsy.vinylscrobbler.data.prefs.SettingsStore
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsApi
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsCollection
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsIdentity
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsRelease
import dev.lsy.vinylscrobbler.data.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Settings that live in memory, everything else about them is the real thing. */
class MemoryDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        transform(state.value).also { state.value = it }
}

fun memorySettings() = SettingsStore(MemoryDataStore())

fun SettingsStore.repository() = SettingsRepository(ContextWrapper(null), this)

class MemoryCollectionDao : CollectionDao {
    val records = MutableStateFlow<List<RecordEntity>>(emptyList())
    val tracks = MutableStateFlow<List<TrackEntity>>(emptyList())
    override fun observeRecords() = records
    override fun observeTracks() = tracks
    override suspend fun recordById(id: Long) = records.value.find { it.id == id }
    override suspend fun tracksFor(recordId: Long) = tracks.value.filter { it.recordId == recordId }
    override suspend fun count() = records.value.size
    override suspend fun insertRecords(records: List<RecordEntity>) { this.records.value += records }
    override suspend fun insertTracks(tracks: List<TrackEntity>) { this.tracks.value += tracks }
    override suspend fun deleteRecords() { records.value = emptyList() }
    override suspend fun deleteTracks() { tracks.value = emptyList() }
    override suspend fun recordIds() = records.value.map { it.id }
    override suspend fun deleteRecordsIn(ids: List<Long>) { records.value = records.value.filterNot { it.id in ids } }
    override suspend fun deleteTracksFor(recordIds: List<Long>) { tracks.value = tracks.value.filterNot { it.recordId in recordIds } }
}

class MemoryScrobbleDao : ScrobbleDao {
    val scrobbles = MutableStateFlow<List<ScrobbleEntity>>(emptyList())
    override fun observeRecent() = scrobbles
    override fun observeCount() = scrobbles.map { it.size }
    override suspend fun insertAll(items: List<ScrobbleEntity>) { scrobbles.value += items }
    override suspend fun clear() { scrobbles.value = emptyList() }
}

class FakeDiscogsApi(private val collection: suspend () -> DiscogsCollection) : DiscogsApi {
    var syncs = 0
    override suspend fun identity() = DiscogsIdentity("someone")
    override suspend fun collection(username: String, perPage: Int, page: Int): DiscogsCollection {
        syncs++
        return collection.invoke()
    }
    override suspend fun release(id: Long) = DiscogsRelease(id = id)
}
