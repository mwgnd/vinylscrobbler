package dev.lsy.vinylscrobbler.data.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * On the first start there is no settings file yet. The app writes it while a dozen screens and
 * flows read it. DataStore before 1.1.3 failed a read that hit that very moment, which closed the app.
 */
class FirstWriteTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `reading while the settings file is created never fails`() = runBlocking {
        repeat(400) { round ->
            val job = Job()
            val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) {
                File(folder.root, "$round.preferences_pb")
            }
            val settings = SettingsStore(store)
            val reads = List(12) { async(Dispatchers.IO) { settings.showOverlay.first() } }
            val write = launch(Dispatchers.IO) { settings.setPreselectAll(true) }
            assertEquals(setOf(true), reads.awaitAll().toSet())
            write.join()
            assertEquals(true, settings.preselectAll.first())
            job.cancelAndJoin()
        }
    }
}
