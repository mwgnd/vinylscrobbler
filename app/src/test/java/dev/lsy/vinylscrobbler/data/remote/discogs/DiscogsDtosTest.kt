package dev.lsy.vinylscrobbler.data.remote.discogs

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The names below are what Discogs sends; a typo in a @SerializedName would silently yield null. */
class DiscogsDtosTest {

    @Test
    fun `reads a search answer`() {
        val hit = Gson().fromJson(
            """{"results":[{"id":5460,"master_id":0,"title":"Miles Davis - Kind Of Blue","cover_image":"https://i.discogs.com/a.jpg"}]}""",
            DiscogsSearchResponse::class.java,
        ).results.single()

        assertEquals(DiscogsSearchResult(5460, "Miles Davis - Kind Of Blue", masterId = 0, coverImage = "https://i.discogs.com/a.jpg"), hit)
    }

    @Test
    fun `reads artists images and parts of a release`() {
        val release = Gson().fromJson(
            """{"id":1,"title":"T","artists":[{"name":"Slam (2)"}],"images":[{"uri":"https://i.discogs.com/b.jpg"}],
               "tracklist":[{"position":"","type_":"index","title":"G","sub_tracks":[{"position":"A1.1","type_":"track","title":"P"}]}]}""",
            DiscogsRelease::class.java,
        )

        assertEquals("Slam (2)", release.artists.single().name)
        assertEquals("https://i.discogs.com/b.jpg", release.images.single().uri)
        assertEquals("A1.1", release.tracklist.single().subTracks?.single()?.position)
    }

    @Test
    fun `missing fields fall back to the defaults`() {
        val release = Gson().fromJson("""{"id":1,"tracklist":[{"position":"A1"}]}""", DiscogsRelease::class.java)

        assertEquals(emptyList<DiscogsImage>(), release.images)
        assertNull(release.tracklist.single().artists)
    }
}
