package dev.lsy.vinylscrobbler.ui.screens

import com.google.gson.JsonObject
import dev.lsy.vinylscrobbler.FakeDiscogsApi
import dev.lsy.vinylscrobbler.MemoryCollectionDao
import dev.lsy.vinylscrobbler.MemoryScrobbleDao
import dev.lsy.vinylscrobbler.data.auth.AuthCoordinator
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsCollection
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmApi
import dev.lsy.vinylscrobbler.data.remote.lastfm.LastFmClient
import dev.lsy.vinylscrobbler.data.repository.AccountsRepository
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.data.repository.ScrobbleRepository
import dev.lsy.vinylscrobbler.domain.model.DiscogsAccount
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/** Signing in from the settings while the demo runs. */
@OptIn(ExperimentalCoroutinesApi::class)
class LeaveDemoTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val store = memorySettings()
    private val dao = MemoryCollectionDao()
    private val discogs = FakeDiscogsApi { DiscogsCollection() }

    private fun lastFm(online: Boolean) = LastFmClient(
        object : LastFmApi {
            override suspend fun call(params: Map<String, String>): JsonObject {
                if (!online) throw IOException("offline")
                // The user has not confirmed in the browser yet.
                if (params["method"] != "auth.getToken") throw IOException("not authorized yet")
                return JsonObject().apply { addProperty("token", "abc") }
            }
        },
        apiKey = "key",
        secret = "secret",
    )

    private class Setup(val viewModel: SettingsViewModel, val coordinator: AuthCoordinator)

    private suspend fun demoSettings(online: Boolean): Setup {
        val client = lastFm(online)
        val collection = CollectionRepository(dao, discogs, store)
        store.setDemoMode(true)
        collection.refresh()
        assertTrue(dao.count() > 0)
        val accounts = AccountsRepository(discogs, client, store)
        val coordinator = AuthCoordinator(store, accounts, null, discogs, client)
        return Setup(
            SettingsViewModel(store.repository(), accounts, collection, ScrobbleRepository(client, store, MemoryScrobbleDao()), coordinator),
            coordinator,
        )
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `connecting last fm ends the demo and leads back to the start screen`() = runTest(dispatcher, timeout = 10.seconds) {
        val setup = demoSettings(online = true)
        val url = async { setup.viewModel.openUrlEvents.first() }
        val toStart = async { setup.viewModel.wiped.first() }

        setup.viewModel.connectLastFm()

        assertTrue(url.await().contains("token=abc"))
        toStart.await()
        setup.coordinator.cancelLastFm()
        assertFalse(store.demoMode.first())
        assertEquals(0, dao.count())
    }

    @Test
    fun `a sign-in that cannot start leaves the demo alone`() = runTest(dispatcher, timeout = 10.seconds) {
        val setup = demoSettings(online = false)

        setup.viewModel.connectLastFm()

        setup.viewModel.state.first { it.accountError != null }
        assertTrue(store.demoMode.first())
        assertTrue(dao.count() > 0)
    }

    @Test
    fun `connecting discogs ends the choice to go without`() = runTest(dispatcher, timeout = 10.seconds) {
        store.setWithoutDiscogs(true)
        store.setDiscogsConnected(DiscogsAccount("someone", 3))

        assertFalse(store.withoutDiscogs.first())
    }
}
