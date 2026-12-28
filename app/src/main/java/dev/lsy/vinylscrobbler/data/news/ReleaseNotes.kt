package dev.lsy.vinylscrobbler.data.news

import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.i18n.pick

enum class NoteKind(private val de: String, private val en: String) {
    NEW("Neu", "New"),
    CHANGED("Geändert", "Changed"),
    FIXED("Behoben", "Fixed");

    fun label(lang: Lang): String = pick(lang, de, en)
}

data class Note(val kind: NoteKind, val de: String, val en: String) {
    fun text(lang: Lang): String = pick(lang, de, en)
}

data class ReleaseNotes(val versionCode: Int, val versionName: String, val notes: List<Note>) {
    /** The same notes for "What's new" in the Play Console. */
    fun storeText(lang: Lang): String = notes.joinToString("\n") { "${it.kind.label(lang)}: ${it.text(lang)}" }
}

/**
 * What each update brought, newest first. Shown once after an update, and the text for the Play
 * Store. Every release needs an entry, a test makes sure of it.
 */
val RELEASES: List<ReleaseNotes> = listOf(
    ReleaseNotes(
        versionCode = 4,
        versionName = "1.2.0",
        notes = listOf(
            Note(
                NoteKind.NEW,
                "Du kannst Platten jetzt suchen und scrobbeln, auch ohne Discogs-Konto.",
                "You can now look up and scrobble records, even without a Discogs account.",
            ),
            Note(
                NoteKind.NEW,
                "Die App zählt pro Woche mit, welche Tracks gescrobbelt werden. " +
                    "Gespeichert werden nur Künstler, Album und Track, keine personenbezogenen Daten und keine IP-Adresse. " +
                    "Die anonyme Statistik kannst du in den Einstellungen abschalten.",
                "The app keeps a weekly count of which tracks are scrobbled. " +
                    "It stores only artist, album and track, no personal data and no IP address. " +
                    "You can turn the anonymous statistics off in the settings.",
            ),
            Note(
                NoteKind.FIXED,
                "Bei Samplern wird jeder Track unter seinem eigenen Künstler gescrobbelt.",
                "On compilations, each track is scrobbled under its own artist.",
            ),
            Note(
                NoteKind.FIXED,
                "Tracks fehlten oder waren falsch sortiert.",
                "Some tracklists had tracks missing or in the wrong order.",
            ),
            Note(
                NoteKind.FIXED,
                "„Alle Daten zurücksetzen“ löscht jetzt alles.",
                "\"Reset all data\" now deletes everything.",
            ),
        ),
    ),
)

/** Up to here the app neither had notes nor remembered which version was opened last. */
const val LAST_VERSION_WITHOUT_NOTES = 3

/**
 * The notes to show on this start.
 *
 * [lastSeen] is the version whose notes were seen last. It is missing on a fresh install, which has
 * nothing to catch up on, and after the first update to a version that keeps track. [updated] tells
 * the two apart.
 */
fun unseenReleases(
    lastSeen: Int?,
    updated: Boolean,
    current: Int,
    releases: List<ReleaseNotes> = RELEASES,
): List<ReleaseNotes> {
    val since = lastSeen ?: if (updated) LAST_VERSION_WITHOUT_NOTES else current
    return releases.filter { it.versionCode in (since + 1)..current }
}
