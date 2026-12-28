package dev.lsy.vinylscrobbler.data.search

import dev.lsy.vinylscrobbler.domain.model.HitKind
import dev.lsy.vinylscrobbler.domain.model.SearchHit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SearchRankingTest {

    private var nextId = 1L
    private fun hit(artist: String, title: String, kind: HitKind = HitKind.ALBUM, id: Long = nextId++) =
        SearchHit(kind = kind, id = id, title = title, artist = artist, coverUrl = null)

    private fun ranked(query: String, vararg hits: SearchHit) = rankHits(query, hits.toList()).map { it.title }

    @Test
    fun `splits artist and title and removes discogs marks`() {
        assertEquals(
            "Simon And Garfunkel" to "Bridge Over Troubled Water",
            splitSearchTitle("Simon And Garfunkel* - Bridge Over Troubled Water"),
        )
        assertEquals(
            "Paul Chambers, Jimmy Cobb" to "Kind Of Blue",
            splitSearchTitle("Paul Chambers (3), Jimmy Cobb - Kind Of Blue"),
        )
    }

    @Test
    fun `only the first dash separates artist and title`() {
        assertEquals(
            "Various" to "Bravo Sommer Smash Hits - 32 Top Hits!",
            splitSearchTitle("Various - Bravo Sommer Smash Hits - 32 Top Hits!"),
        )
    }

    @Test
    fun `a hit without a dash is all title`() {
        assertEquals("" to "Untitled", splitSearchTitle("Untitled"))
    }

    @Test
    fun `exact artist first, then all words, then the rest in discogs order`() {
        assertEquals(
            listOf("Bleach", "Nevermind", "Nirvana", "Manic Nirvana", "Other"),
            ranked(
                "nirvana",
                hit("Someone", "Other"),
                hit("Charles Lloyd", "Nirvana"),
                hit("Nirvana", "Bleach"),
                hit("Robert Plant", "Manic Nirvana"),
                hit("Nirvana", "Nevermind"),
            ),
        )
    }

    @Test
    fun `words may be spread over artist and title`() {
        assertEquals(
            listOf("Homework", "Discovery"),
            ranked("daft punk homework", hit("Daft Punk", "Discovery"), hit("Daft Punk", "Homework")),
        )
    }

    @Test
    fun `case accents and umlauts do not matter`() {
        assertEquals(
            listOf("4630 Bochum", "Land Unter"),
            ranked("GRONEMEYER bochum", hit("Herbert Grönemeyer", "Land Unter"), hit("Herbert Grönemeyer", "4630 Bochum")),
        )
    }

    @Test
    fun `symbol only queries put the exact artist first and keep the rest`() {
        assertEquals(
            listOf("Louden Up Now", "First", "Second"),
            ranked("!!!", hit("A", "First"), hit("!!!", "Louden Up Now"), hit("B", "Second")),
        )
    }

    @Test
    fun `non latin queries match`() {
        assertEquals(listOf("BL", "Other"), ranked("女王蜂", hit("ENVii", "Other"), hit("女王蜂", "BL")))
    }

    @Test
    fun `album and pressing with the same id have different keys`() {
        assertNotEquals(hit("A", "T", HitKind.ALBUM, id = 7).key, hit("A", "T", HitKind.PRESSING, id = 7).key)
    }

    @Test
    fun `a pressing and its album count as the same record`() {
        assertEquals(
            hit("A", "T", HitKind.ALBUM, id = 7).key,
            hit("A", "T", HitKind.PRESSING, id = 99).copy(albumId = 7).key,
        )
    }
}
