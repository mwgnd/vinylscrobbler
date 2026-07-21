package dev.lsy.vinylscrobbler.data.demo

import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.domain.model.Side
import dev.lsy.vinylscrobbler.domain.model.Track

private data class DemoAlbum(val title: String, val artist: String, val style: Int)

private val ALBUMS = listOf(
    DemoAlbum("Kind of Blue", "Miles Davis", 1),
    DemoAlbum("A Love Supreme", "John Coltrane", 2),
    DemoAlbum("Head Hunters", "Herbie Hancock", 3),
    DemoAlbum("Time Out", "The Dave Brubeck Quartet", 7),
    DemoAlbum("Mingus Ah Um", "Charles Mingus", 16),
    DemoAlbum("Speak No Evil", "Wayne Shorter", 6),
    DemoAlbum("The Shape of Jazz to Come", "Ornette Coleman", 13),
    DemoAlbum("Maiden Voyage", "Herbie Hancock", 15),
    DemoAlbum("Moanin'", "Art Blakey & The Jazz Messengers", 12),
    DemoAlbum("Ella and Louis", "Ella Fitzgerald & Louis Armstrong", 4),
    DemoAlbum("Mystery of Love", "Larry Heard", 8),
    DemoAlbum("Trioness", "Kerri Chandler", 5),
    DemoAlbum("Acid Tracks", "Phuture", 9),
    DemoAlbum("Warehouse Classics Vol. 1", "Frankie Knuckles", 14),
    DemoAlbum("Homework", "Daft Punk", 10),
    DemoAlbum("Settle", "Disclosure", 11),
    DemoAlbum("99.9%", "Kaytranada", 8),
    DemoAlbum("Moment", "Peggy Gou", 16),
    DemoAlbum("The Album", "Masters at Work", 2),
    DemoAlbum("Paradise", "Inner City", 15),
    DemoAlbum("Deep Space", "Model 500", 6),
    DemoAlbum("Phylyps Trak", "Basic Channel", 7),
    DemoAlbum("Strings of Life", "Rhythim Is Rhythim", 1),
    DemoAlbum("Energy Flash", "Joey Beltram", 9),
    DemoAlbum("Waveform Transmission Vol. 1", "Jeff Mills", 14),
    DemoAlbum("Surrender", "The Chemical Brothers", 2),
    DemoAlbum("Selected Ambient Works 85–92", "Aphex Twin", 13),
    DemoAlbum("Sheet One", "Plastikman", 14),
    DemoAlbum("Shot in the Dark", "Laurent Garnier", 11),
    DemoAlbum("Revolution for Change", "Underground Resistance", 12),
    DemoAlbum("Bloom", "Beach House", 8),
    DemoAlbum("Currents", "Tame Impala", 10),
    DemoAlbum("AM", "Arctic Monkeys", 1),
    DemoAlbum("Unknown Pleasures", "Joy Division", 6),
    DemoAlbum("The Queen Is Dead", "The Smiths", 3),
    DemoAlbum("OK Computer", "Radiohead", 4),
    DemoAlbum("In the Aeroplane Over the Sea", "Neutral Milk Hotel", 5),
    DemoAlbum("Is This It", "The Strokes", 7),
    DemoAlbum("Funeral", "Arcade Fire", 1),
    DemoAlbum("Modern Vampires of the City", "Vampire Weekend", 13),
)

private val LABELS = listOf("COLUMBIA", "BLUE NOTE", "IMPULSE!", "ATLANTIC", "VERVE", "PRESTIGE", "RIVERSIDE", "DEF JAM")
private val TRACK_POOL = listOf(
    "Opening", "Night Drive", "After Hours", "Interlude", "Slow Motion", "Reprise",
    "Undertow", "Meridian", "Static", "Velvet", "Low End", "Horizon",
    "Drift", "Pulse", "Echoes", "Last Call",
)

object DemoData {

    fun records(): List<Record> = ALBUMS.mapIndexed { index, album ->
        val id = (index + 1).toLong()
        Record(
            id = id,
            title = album.title,
            artist = album.artist,
            coverUrl = null,
            catalogNumber = catalogFor(index, album),
            format = "LP · 12″",
            sides = sidesFor(index, album),
            coverStyle = album.style,
        )
    }

    private fun catalogFor(index: Int, album: DemoAlbum): String =
        if (album.title == "Kind of Blue") {
            "COLUMBIA · CL 1355"
        } else {
            val label = LABELS[index % LABELS.size]
            val num = 1000 + index * 7
            "$label · $num"
        }

    private fun sidesFor(index: Int, album: DemoAlbum): List<Side> {
        if (album.title == "Kind of Blue") {
            return listOf(
                Side("SEITE A", listOf(Track("A1", "So What"), Track("A2", "Freddie Freeloader"), Track("A3", "Blue in Green"))),
                Side("SEITE B", listOf(Track("B1", "All Blues"), Track("B2", "Flamenco Sketches"))),
            )
        }
        val seed = index * 3 + album.style
        val aCount = 3 + (seed % 2)
        val bCount = 2 + ((seed / 2) % 3)
        var cursor = seed
        fun nextTitle(): String {
            val t = TRACK_POOL[cursor % TRACK_POOL.size]
            cursor += 5
            return t
        }
        val sideA = (1..aCount).map { Track("A$it", nextTitle()) }
        val sideB = (1..bCount).map { Track("B$it", nextTitle()) }
        return listOf(Side("SEITE A", sideA), Side("SEITE B", sideB))
    }
}
