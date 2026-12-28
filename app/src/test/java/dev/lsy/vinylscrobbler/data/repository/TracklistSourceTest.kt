package dev.lsy.vinylscrobbler.data.repository

import dev.lsy.vinylscrobbler.domain.model.HitKind
import dev.lsy.vinylscrobbler.domain.model.Record
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TracklistSourceTest {

    private val record = Record(
        id = 5460, title = "Kind Of Blue", artist = "Miles Davis", coverUrl = null,
        catalogNumber = null, format = null, sides = emptyList(), coverStyle = 0,
    )

    private inner class FakeSearch : RecordSearch {
        val opened = mutableListOf<Pair<HitKind, Long>>()
        override suspend fun records(query: String) = error("not used")
        override suspend fun moreAlbums(query: String) = error("not used")
        override suspend fun record(kind: HitKind, id: Long): Result<Record> {
            opened += kind to id
            return Result.success(record)
        }
    }

    @Test
    fun `search source loads the hit it was opened with`() = runTest {
        val search = FakeSearch()

        assertEquals(record, SearchTracklistSource(HitKind.PRESSING, 7, search).load().getOrThrow())
        assertEquals(listOf(HitKind.PRESSING to 7L), search.opened)
    }

    @Test
    fun `checking a search record before scrobbling costs no request`() = runTest {
        val search = FakeSearch()

        assertTrue(SearchTracklistSource(HitKind.ALBUM, 7, search).available.first())
        assertTrue(search.opened.isEmpty())
    }

    @Test
    fun `search source links to the album page`() {
        assertEquals("https://www.discogs.com/master/5460", SearchTracklistSource(HitKind.ALBUM, 5460, FakeSearch()).discogsUrl)
    }

    @Test
    fun `search source links to the release page`() {
        assertEquals("https://www.discogs.com/release/1", SearchTracklistSource(HitKind.PRESSING, 1, FakeSearch()).discogsUrl)
    }
}
