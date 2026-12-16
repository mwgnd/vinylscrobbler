package dev.lsy.vinylscrobbler.data

import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsRelease
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class MappersTest {

    @Test
    fun `strips the discogs disambiguator suffix`() {
        assertEquals("Anne", "Anne (43)".stripDiscogsDisambiguator())
        assertEquals("Anne", "Anne (2)".stripDiscogsDisambiguator())
        assertEquals("Anne", "Anne (1234)".stripDiscogsDisambiguator())
    }

    @Test
    fun `leaves meaningful parentheses alone`() {
        assertEquals("Sunny Day Real Estate (Live)", "Sunny Day Real Estate (Live)".stripDiscogsDisambiguator())
        assertEquals("Blink-182 (12345)", "Blink-182 (12345)".stripDiscogsDisambiguator())
        assertEquals("Front 242", "Front 242".stripDiscogsDisambiguator())
    }

    @Test
    fun `falls back to the original when stripping would empty the name`() {
        assertEquals("(43)", "(43)".stripDiscogsDisambiguator())
    }

    @Test
    fun `groups tracks into sides by position letter and keeps play order`() {
        val release = DiscogsRelease(
            id = 1,
            tracklist = listOf(
                DiscogsTrack(position = "A1", title = "One"),
                DiscogsTrack(position = "B1", title = "Three"),
                DiscogsTrack(position = "A2", title = "Two"),
                DiscogsTrack(position = "B2", title = "Four"),
            ),
        )

        val tracks = release.toTrackEntities(recordId = 1)

        assertEquals(listOf("A", "A", "B", "B"), tracks.map { it.sideName })
        assertEquals(listOf("One", "Two", "Three", "Four"), tracks.map { it.title })
        assertEquals(listOf(0, 1, 2, 3), tracks.map { it.sortIndex })
    }

    @Test
    fun `keeps numbered tracklists as one side in discogs order`() {
        val release = DiscogsRelease(
            id = 1,
            tracklist = (1..12).map { n -> DiscogsTrack(position = "$n", title = "Track $n") },
        )

        val tracks = release.toTrackEntities(recordId = 1)

        assertEquals(List(12) { "" }, tracks.map { it.sideName })
        assertEquals((1..12).map { "$it" }, tracks.map { it.position })
        assertEquals((0 until 12).toList(), tracks.map { it.sortIndex })
    }

    @Test
    fun `skips headings and entries without a position or title`() {
        val release = DiscogsRelease(
            id = 1,
            tracklist = listOf(
                DiscogsTrack(position = "", title = "Side A", type = "heading"),
                DiscogsTrack(position = "A1", title = "Real", type = "track"),
                DiscogsTrack(position = "A2", title = null),
                DiscogsTrack(position = null, title = "No position"),
            ),
        )

        val tracks = release.toTrackEntities(recordId = 1)

        assertEquals(1, tracks.size)
        assertEquals("Real", tracks.single().title)
    }
}
