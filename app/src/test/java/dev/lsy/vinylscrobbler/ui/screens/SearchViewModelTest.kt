package dev.lsy.vinylscrobbler.ui.screens

import dev.lsy.vinylscrobbler.data.repository.FoundRecords
import dev.lsy.vinylscrobbler.data.repository.RecordSearch
import dev.lsy.vinylscrobbler.data.repository.SearchException
import dev.lsy.vinylscrobbler.data.repository.SearchFailure
import dev.lsy.vinylscrobbler.domain.model.HitKind
import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.domain.model.SearchHit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val search = FakeSearch()

    private class FakeSearch : RecordSearch {
        val queries = mutableListOf<String>()
        val moreQueries = mutableListOf<String>()
        var records: suspend (String) -> Result<FoundRecords> = { found(pressing(1), pressing(2)) }
        var more: suspend (String) -> Result<List<SearchHit>> = { Result.success(listOf(album(1))) }

        override suspend fun records(query: String): Result<FoundRecords> {
            queries += query
            return records.invoke(query)
        }
        override suspend fun moreAlbums(query: String): Result<List<SearchHit>> {
            moreQueries += query
            return more.invoke(query)
        }
        override suspend fun record(kind: HitKind, id: Long): Result<Record> = error("not used")
    }

    private companion object {
        fun album(id: Long) = SearchHit(HitKind.ALBUM, id, "Album $id", "Artist", null)
        fun pressing(id: Long, albumId: Long? = null) = SearchHit(HitKind.PRESSING, id, "Pressing $id", "Artist", null, albumId)
        fun found(vararg hits: SearchHit, complete: Boolean = false) = Result.success(FoundRecords(hits.toList(), complete))
        fun <T> failed(failure: SearchFailure) = Result.failure<T>(SearchException(failure, IOException()))
    }

    private val SearchViewModel.ids get() = state.value.hits.map { it.id }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `one character does not search`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(search)
        viewModel.setQuery(" m ")
        advanceUntilIdle()

        assertTrue(search.queries.isEmpty())
        assertEquals(SearchPhase.Idle, viewModel.state.value.phase)
    }

    @Test
    fun `searches once after a 500 ms pause`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(search)
        listOf("mi", "mil", "miles").forEach { viewModel.setQuery(it); advanceTimeBy(300) }
        advanceTimeBy(199)
        assertTrue(search.queries.isEmpty())

        advanceUntilIdle()

        assertEquals(listOf("miles"), search.queries)
        assertEquals(SearchPhase.Results, viewModel.state.value.phase)
        assertEquals(listOf(1L, 2L), viewModel.ids)
    }

    @Test
    fun `a slow old answer never replaces newer hits`() = runTest(dispatcher) {
        // NonCancellable stands for an answer that is already on its way when the user types on.
        search.records = { query ->
            withContext(NonCancellable) { delay(if (query == "old") 5_000 else 100) }
            found(pressing(if (query == "old") 1 else 2))
        }
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("old")
        advanceTimeBy(600)
        viewModel.setQuery("new")
        advanceUntilIdle()

        assertEquals(listOf(2L), viewModel.ids)
    }

    @Test
    fun `typing on shows no error`() = runTest(dispatcher) {
        search.records = { delay(1_000); found(pressing(1)) }
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("mile")
        advanceTimeBy(700)
        viewModel.setQuery("miles")
        runCurrent()

        assertEquals(SearchPhase.Loading, viewModel.state.value.phase)
        advanceUntilIdle()
        assertEquals(SearchPhase.Results, viewModel.state.value.phase)
    }

    @Test
    fun `a trailing space does not search again`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("miles")
        advanceUntilIdle()
        viewModel.setQuery("miles ")
        advanceUntilIdle()

        assertEquals(listOf("miles"), search.queries)
        assertEquals("miles ", viewModel.state.value.query)
        assertEquals(2, viewModel.state.value.hits.size)
    }

    @Test
    fun `a full page offers to load more`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("miles")
        advanceUntilIdle()

        assertEquals(MoreState.AVAILABLE, viewModel.state.value.more)
        assertTrue(search.moreQueries.isEmpty())
    }

    @Test
    fun `complete results offer nothing more`() = runTest(dispatcher) {
        search.records = { found(pressing(1), complete = true) }
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("portishead dummy")
        advanceUntilIdle()
        viewModel.loadMore()
        advanceUntilIdle()

        assertEquals(MoreState.HIDDEN, viewModel.state.value.more)
        assertTrue(search.moreQueries.isEmpty())
    }

    @Test
    fun `nothing found ends without a second request`() = runTest(dispatcher) {
        search.records = { found(complete = true) }
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("radiohed")
        advanceUntilIdle()

        assertEquals(SearchUiState(query = "radiohed", phase = SearchPhase.Results), viewModel.state.value)
        assertTrue(search.moreQueries.isEmpty())
    }

    @Test
    fun `more albums are appended below without those already shown`() = runTest(dispatcher) {
        search.records = { found(pressing(1, albumId = 70), pressing(2)) }
        // 70 is shown as a pressing, 2 is an album that merely shares its number, 71 comes twice.
        search.more = { Result.success(listOf(album(70), album(2), album(71), album(71))) }
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("miles")
        advanceUntilIdle()
        repeat(2) { viewModel.loadMore() }
        advanceUntilIdle()

        assertEquals(listOf("miles"), search.moreQueries)
        assertEquals(listOf(1L, 2L, 2L, 71L), viewModel.ids)
        assertEquals(MoreState.HIDDEN, viewModel.state.value.more)
    }

    @Test
    fun `failed more keeps the hits and can be repeated`() = runTest(dispatcher) {
        search.more = { failed(SearchFailure.OTHER) }
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("miles")
        advanceUntilIdle()
        viewModel.loadMore()
        advanceUntilIdle()

        assertEquals(listOf(1L, 2L), viewModel.ids)
        assertEquals(MoreState.FAILED, viewModel.state.value.more)

        search.more = { Result.success(listOf(album(3))) }
        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L, 3L), viewModel.ids)
    }

    @Test
    fun `typing on drops further albums still loading`() = runTest(dispatcher) {
        search.more = { withContext(NonCancellable) { delay(5_000) }; Result.success(listOf(album(9))) }
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("miles")
        advanceUntilIdle()
        viewModel.loadMore()
        runCurrent()
        viewModel.setQuery("coltrane")
        advanceUntilIdle()

        assertEquals(listOf(1L, 2L), viewModel.ids)
        assertEquals(MoreState.AVAILABLE, viewModel.state.value.more)
    }

    @Test
    fun `rate limit is kept apart from other failures and retry searches again`() = runTest(dispatcher) {
        search.records = { failed(SearchFailure.RATE_LIMIT) }
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("miles")
        advanceUntilIdle()
        assertEquals(SearchPhase.Failed(SearchFailure.RATE_LIMIT), viewModel.state.value.phase)

        search.records = { found(pressing(1)) }
        viewModel.retry()
        advanceUntilIdle()
        assertEquals(SearchPhase.Results, viewModel.state.value.phase)
        assertEquals(listOf("miles", "miles"), search.queries)
    }

    @Test
    fun `clearing the field returns to idle`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(search)
        viewModel.setQuery("miles")
        advanceUntilIdle()
        viewModel.setQuery("")
        advanceUntilIdle()

        assertEquals(SearchUiState(), viewModel.state.value)
    }
}
