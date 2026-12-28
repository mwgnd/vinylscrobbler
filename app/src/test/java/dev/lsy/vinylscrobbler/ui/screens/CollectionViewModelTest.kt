package dev.lsy.vinylscrobbler.ui.screens

import dev.lsy.vinylscrobbler.FakeDiscogsApi
import dev.lsy.vinylscrobbler.MemoryCollectionDao
import dev.lsy.vinylscrobbler.data.db.RecordEntity
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsBasicInfo
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsCollection
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsCollectionItem
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.memorySettings
import dev.lsy.vinylscrobbler.repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Opening the collection with nothing cached, as after connecting Discogs from the search. */
@OptIn(ExperimentalCoroutinesApi::class)
class CollectionViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val oneRecord = DiscogsCollection(listOf(DiscogsCollectionItem(1, DiscogsBasicInfo(title = "Kind Of Blue"))))

    private fun viewModel(api: FakeDiscogsApi): CollectionViewModel {
        val settings = memorySettings()
        return CollectionViewModel(CollectionRepository(MemoryCollectionDao(), api, settings), settings.repository())
    }

    private val CollectionViewModel.content get() = state.value.content

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the first sync shows as loading and runs once`() = runTest(dispatcher) {
        val api = FakeDiscogsApi { delay(5_000); oneRecord }
        val viewModel = viewModel(api)
        runCurrent()

        assertEquals(CollectionContent.LOADING, viewModel.content)
        viewModel.refresh() // an impatient tap
        advanceUntilIdle()
        assertEquals(CollectionContent.RECORDS, viewModel.content)
        assertEquals(1, api.syncs)
    }

    @Test
    fun `a failed first sync says so and can be repeated`() = runTest(dispatcher) {
        var online = false
        val viewModel = viewModel(FakeDiscogsApi { if (online) oneRecord else throw IOException("offline") })
        advanceUntilIdle()
        assertEquals(CollectionContent.SYNC_FAILED, viewModel.content)

        online = true
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(CollectionContent.RECORDS, viewModel.content)
    }

    @Test
    fun `an empty collection is not a failed search`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeDiscogsApi { DiscogsCollection() })
        advanceUntilIdle()

        assertEquals(CollectionContent.EMPTY, viewModel.content)
    }

    @Test
    fun `a cached collection emptied from the settings does not load forever`() = runTest(dispatcher) {
        val dao = MemoryCollectionDao()
        dao.records.value = listOf(RecordEntity(1, "Kind Of Blue", "Miles Davis", null, null, null, 0))
        val api = FakeDiscogsApi { DiscogsCollection() }
        val settings = memorySettings()
        val viewModel = CollectionViewModel(CollectionRepository(dao, api, settings), settings.repository())
        advanceUntilIdle()
        assertEquals(CollectionContent.RECORDS, viewModel.content)

        dao.records.value = emptyList()
        advanceUntilIdle()
        assertEquals(CollectionContent.EMPTY, viewModel.content)
        assertEquals(0, api.syncs)
    }

    @Test
    fun `a query without match is a failed search`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeDiscogsApi { oneRecord })
        advanceUntilIdle()
        viewModel.setQuery("coltrane")

        assertEquals(CollectionContent.NO_MATCH, viewModel.content)
    }
}
