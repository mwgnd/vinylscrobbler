package dev.lsy.vinylscrobbler.data

import dev.lsy.vinylscrobbler.data.db.RecordEntity
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsArtist
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsRelease
import dev.lsy.vinylscrobbler.data.remote.discogs.DiscogsTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    private fun release(vararg tracks: DiscogsTrack) = DiscogsRelease(id = 1, tracklist = tracks.toList())

    /** A group as Discogs sends it: no position of its own, the parts carry them. */
    private fun index(title: String, vararg parts: Pair<String, String>) = DiscogsTrack(
        position = "",
        title = title,
        type = "index",
        subTracks = parts.map { (position, part) -> DiscogsTrack(position = position, title = part, type = "track") },
    )

    @Test
    fun `strips the part suffix from a group position`() {
        mapOf(
            "A1.1" to "A1", "D2-1" to "D2", "Aa" to "A", "B1a" to "B1", "A.I" to "A", "A.10" to "A",
            "A2 Part I" to "A2", "1.1" to "1", "A1" to "A1", "A" to "A", "A-1" to "A-1", "1-03" to "1-03",
        ).forEach { (raw, expected) -> assertEquals(raw, expected, groupPosition(raw)) }
    }

    @Test
    fun `parts sharing a position become one track named after the group`() {
        val tracks = release(
            index("Shine On You Crazy Diamond (1-5)", "A1.1" to "Part 1", "A1.2" to "Part 2"),
            DiscogsTrack(position = "A2", title = "Welcome To The Machine", type = "track"),
        ).toTrackEntities(recordId = 1)

        assertEquals(
            listOf("A1" to "Shine On You Crazy Diamond (1-5)", "A2" to "Welcome To The Machine"),
            tracks.map { it.position to it.title },
        )
    }

    @Test
    fun `parts with their own positions stay separate and land on their side`() {
        val tracks = release(index("Symphony No. 1", "A1" to "I", "A2" to "II", "B1" to "III"))
            .toTrackEntities(recordId = 1)

        assertEquals(listOf("Symphony No. 1: I", "Symphony No. 1: II", "Symphony No. 1: III"), tracks.map { it.title })
        assertEquals(listOf("A", "A", "B"), tracks.map { it.sideName })
    }

    @Test
    fun `a group with its own position stays one track`() {
        val group = index("Medley", "" to "First", "" to "Second").copy(position = "B3")

        val track = release(group).toTrackEntities(recordId = 1).single()

        assertEquals("B3" to "Medley", track.position to track.title)
    }

    @Test
    fun `a group without any usable part is skipped`() {
        assertTrue(release(index("Empty")).toTrackEntities(recordId = 1).isEmpty())
    }

    @Test
    fun `a track keeps its own artist without the discogs suffix`() {
        val track = release(
            DiscogsTrack(position = "A1", title = "Positive Education", artists = listOf(DiscogsArtist("Slam (2)"))),
        ).toTrackEntities(recordId = 1).single()

        assertEquals("Slam", track.artist)
    }

    @Test
    fun `only a track artist that differs from the record artist reaches the tracklist`() {
        val tracks = release(
            DiscogsTrack(position = "A1", title = "Own", artists = listOf(DiscogsArtist("Kruder & Dorfmeister"))),
            DiscogsTrack(position = "A2", title = "Guest", artists = listOf(DiscogsArtist("Bomb The Bass"))),
            DiscogsTrack(position = "A3", title = "Plain"),
        ).toTrackEntities(recordId = 1)

        val shown = record(artist = "Kruder & Dorfmeister").toDomain(tracks).allTracks

        assertNull(shown[0].artist)
        assertEquals("Bomb The Bass", shown[1].artist)
        assertNull(shown[2].artist)
    }

    private fun record(artist: String) = RecordEntity(
        id = 1, title = "DJ-Kicks", artist = artist, coverUrl = null, catalogNumber = null, format = null, coverStyle = 0,
    )
}
