package dev.lsy.vinylscrobbler.ui.nav

import dev.lsy.vinylscrobbler.domain.model.SearchHit

object Routes {
    const val CONNECT = "connect"
    const val COLLECTION = "collection"
    const val TRACKLIST = "tracklist/{recordId}"
    const val SEARCH = "search"
    const val SEARCH_TRACKLIST = "search/{kind}/{id}"
    const val SETTINGS = "settings"
    const val SCROBBLES = "scrobbles"
    const val LOG = "log"

    fun tracklist(recordId: Long): String = "tracklist/$recordId"

    fun searchTracklist(hit: SearchHit): String = "search/${hit.kind.name}/${hit.id}"
}

/** The screen the app opens with. Scrobbling needs Last.fm, so without it only the demo skips setup. */
fun startRoute(discogs: Boolean, lastFm: Boolean, demo: Boolean, withoutDiscogs: Boolean): String = when {
    demo || (discogs && lastFm) -> Routes.COLLECTION
    lastFm && withoutDiscogs -> Routes.SEARCH
    else -> Routes.CONNECT
}
