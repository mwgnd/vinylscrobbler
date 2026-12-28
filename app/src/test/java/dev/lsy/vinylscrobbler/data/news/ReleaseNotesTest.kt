package dev.lsy.vinylscrobbler.data.news

import dev.lsy.vinylscrobbler.BuildConfig
import dev.lsy.vinylscrobbler.i18n.Lang
import dev.lsy.vinylscrobbler.memorySettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesTest {

    private val releases = listOf(6, 5, 4).map { ReleaseNotes(it, "1.$it", listOf(Note(NoteKind.NEW, "Neu $it", "New $it"))) }

    private fun unseen(lastSeen: Int?, updated: Boolean, current: Int) =
        unseenReleases(lastSeen, updated, current, releases).map { it.versionCode }

    @Test
    fun `an update shows its notes until they were seen`() {
        assertEquals(listOf(5), unseen(lastSeen = 4, updated = true, current = 5))
        assertEquals(emptyList<Int>(), unseen(lastSeen = 5, updated = true, current = 5))
    }

    @Test
    fun `skipped versions are caught up on, newest first`() {
        assertEquals(listOf(6, 5), unseen(lastSeen = 4, updated = true, current = 6))
    }

    @Test
    fun `a fresh install shows nothing`() {
        assertEquals(emptyList<Int>(), unseen(lastSeen = null, updated = false, current = 5))
    }

    @Test
    fun `coming from a version that kept no record shows everything since`() {
        assertEquals(listOf(5, 4), unseen(lastSeen = null, updated = true, current = 5))
    }

    @Test
    fun `notes for a version still to come stay hidden`() {
        assertEquals(listOf(4), unseen(lastSeen = 3, updated = true, current = 4))
    }

    @Test
    fun `erasing all data does not bring old news back`() = runTest {
        val settings = memorySettings()
        assertNull(settings.lastSeenVersion.first())
        settings.setLastSeenVersion(5)
        settings.resetAll()
        assertEquals(5, settings.lastSeenVersion.first())
    }

    /** Fails when the version was raised and nobody wrote down what is new. */
    @Test
    fun `this version has notes`() {
        val current = BuildConfig.VERSION_CODE
        assertTrue(
            "No release notes for versionCode $current, add them to RELEASES",
            current <= LAST_VERSION_WITHOUT_NOTES || RELEASES.any { it.versionCode == current && it.versionName == BuildConfig.VERSION_NAME },
        )
    }

    @Test
    fun `releases run from new to old and none is empty`() {
        val codes = RELEASES.map { it.versionCode }
        assertEquals(codes.distinct().sortedDescending(), codes)
        RELEASES.forEach { release -> assertTrue(release.versionName, release.notes.isNotEmpty()) }
    }

    /** Google Play takes 500 characters per language. */
    @Test
    fun `the notes fit into the play store`() {
        for (release in RELEASES) for (lang in Lang.entries) {
            val text = release.storeText(lang)
            assertTrue("${release.versionName} $lang: ${text.length} characters", text.length <= 500)
        }
    }
}
