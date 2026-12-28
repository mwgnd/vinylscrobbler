package dev.lsy.vinylscrobbler.ui.screens

import coil.Coil
import coil.ComponentRegistry
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.DefaultRequestOptions
import coil.request.Disposable
import coil.request.ImageRequest
import coil.request.ImageResult
import com.google.gson.JsonObject
import dev.lsy.vinylscrobbler.FakeDiscogsApi
import dev.lsy.vinylscrobbler.MemoryCollectionDao
import dev.lsy.vinylscrobbler.MemoryScrobbleDao
import dev.lsy.vinylscrobbler.data.auth.AuthCoordinator
import dev.lsy.vinylscrobbler.data.log.ActivityLog
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsCollection
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmApi
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.data.repository.AccountsRepository
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.data.repository.ScrobbleRepository
import dev.lsy.vinylscrobbler.memorySettings
import dev.lsy.vinylscrobbler.repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/** "Reset all data" has to leave nothing behind that the user brought into the app. */
@OptIn(ExperimentalCoroutinesApi::class)
class ResetAllDataTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val store = memorySettings()
    private val collectionDao = MemoryCollectionDao()
    private val discogs = FakeDiscogsApi { DiscogsCollection() }
    private val lastFm = LastFmClient(
        object : LastFmApi {
            override suspend fun call(params: Map<String, String>): JsonObject = throw IOException("offline")
        },
        apiKey = "key",
        secret = "secret",
    )

    private suspend fun filledSettings(): SettingsViewModel {
        val collection = CollectionRepository(collectionDao, discogs, store)
        store.setDemoMode(true)
        collection.refresh()
        assertTrue(collectionDao.count() > 0)
        assertTrue(collectionDao.tracks.value.isNotEmpty())
        assertTrue(ActivityLog.entries.value.isNotEmpty())
        val accounts = AccountsRepository(discogs, lastFm, store)
        return SettingsViewModel(
            store.repository(),
            accounts,
            collection,
            ScrobbleRepository(lastFm, store, MemoryScrobbleDao()),
            AuthCoordinator(store, accounts, null, discogs, lastFm),
        )
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        Coil.setImageLoader(NoImages)
    }

    @After
    fun tearDown() {
        Coil.reset()
        Dispatchers.resetMain()
    }

    @Test
    fun `the second tap also deletes the collection and the log`() = runTest(dispatcher, timeout = 10.seconds) {
        val viewModel = filledSettings()
        val toStart = async { viewModel.wiped.first() }

        viewModel.onWipeTap()
        viewModel.onWipeTap()
        toStart.await()

        assertEquals(0, collectionDao.count())
        assertTrue(collectionDao.tracks.value.isEmpty())
        assertTrue(ActivityLog.entries.value.isEmpty())
    }

    @Test
    fun `a single tap deletes nothing`() = runTest(dispatcher, timeout = 10.seconds) {
        val viewModel = filledSettings()

        viewModel.onWipeTap()

        assertTrue(viewModel.state.value.wipeArmed)
        assertTrue(collectionDao.count() > 0)
        assertTrue(ActivityLog.entries.value.isNotEmpty())
    }
}

/** Coil's own loader needs Android. The reset only asks it for the disk cache. */
private object NoImages : ImageLoader {
    override val defaults = DefaultRequestOptions()
    override val components = ComponentRegistry()
    override val memoryCache: MemoryCache? = null
    override val diskCache: DiskCache? = null
    override fun enqueue(request: ImageRequest): Disposable = error("no images in this test")
    override suspend fun execute(request: ImageRequest): ImageResult = error("no images in this test")
    override fun shutdown() = Unit
    override fun newBuilder(): ImageLoader.Builder = error("no images in this test")
}
