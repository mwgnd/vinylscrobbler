package dev.lsy.vinylscrobbler.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Test

class StartRouteTest {

    @Test
    fun `start route follows accounts, demo and choice`() {
        assertEquals(Routes.COLLECTION, startRoute(discogs = true, lastFm = true, demo = false, withoutDiscogs = false))
        assertEquals(Routes.COLLECTION, startRoute(discogs = false, lastFm = false, demo = true, withoutDiscogs = true))
        assertEquals(Routes.SEARCH, startRoute(discogs = false, lastFm = true, demo = false, withoutDiscogs = true))
        assertEquals(Routes.CONNECT, startRoute(discogs = false, lastFm = false, demo = false, withoutDiscogs = true))
        assertEquals(Routes.CONNECT, startRoute(discogs = false, lastFm = true, demo = false, withoutDiscogs = false))
        assertEquals(Routes.CONNECT, startRoute(discogs = true, lastFm = false, demo = false, withoutDiscogs = false))
    }
}
