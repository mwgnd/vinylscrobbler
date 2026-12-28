package dev.lsy.vinylscrobbler.ui.screens

import dev.lsy.vinylscrobbler.domain.model.Record
import dev.lsy.vinylscrobbler.domain.model.Side
import dev.lsy.vinylscrobbler.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TracklistUiStateTest {

    private fun record(vararg tracks: Track) = Record(
        id = 1, title = "T", artist = "A", coverUrl = null, catalogNumber = null, format = null,
        sides = if (tracks.isEmpty()) emptyList() else listOf(Side("A", tracks.toList())), coverStyle = 0,
    )

    @Test
    fun `tracks are missing when loading ended without any`() {
        assertTrue(TracklistUiState(record = null, loading = false).tracksMissing)
        assertTrue(TracklistUiState(record = record(), loading = false).tracksMissing)
    }

    @Test
    fun `tracks are not missing while loading`() {
        assertFalse(TracklistUiState(record = null).tracksMissing)
        assertFalse(TracklistUiState(record = record(), loading = true).tracksMissing)
    }

    @Test
    fun `tracks are not missing once they are there`() {
        assertFalse(TracklistUiState(record = record(Track("A1", "So What")), loading = false).tracksMissing)
    }

    @Test
    fun `tracks sharing a position are selected one by one`() {
        val first = Track("A", "Medley 1")
        val second = Track("A", "Medley 2")
        val state = TracklistUiState(record = record(first, second), loading = false).toggled(listOf(1))

        assertEquals(listOf(second), state.selectedTracks)
        assertEquals(1, state.selectedCount)
        assertFalse(state.allSelected)
        assertTrue(state.toggled(listOf(0)).allSelected)
    }

    @Test
    fun `toggling a side completes it first and clears it after`() {
        val state = TracklistUiState(record = record(Track("A1", "One"), Track("A2", "Two"), Track("B1", "Three")), loading = false)
            .toggled(listOf(0))

        val completed = state.toggled(listOf(0, 1))
        assertEquals(setOf(0, 1), completed.selected)
        assertEquals(emptySet<Int>(), completed.toggled(listOf(0, 1)).selected)
    }

    @Test
    fun `changing the selection clears the last result`() {
        val state = TracklistUiState(record = record(Track("A1", "One")), lastScrobbled = true, error = "x").toggled(listOf(0))

        assertFalse(state.lastScrobbled)
        assertNull(state.error)
    }
}
