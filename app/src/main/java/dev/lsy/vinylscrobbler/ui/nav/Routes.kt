package dev.lsy.vinylscrobbler.ui.nav

object Routes {
    const val CONNECT = "connect"
    const val COLLECTION = "collection"
    const val TRACKLIST = "tracklist/{recordId}"
    const val SETTINGS = "settings"
    const val SCROBBLES = "scrobbles"

    fun tracklist(recordId: Long): String = "tracklist/$recordId"
}
