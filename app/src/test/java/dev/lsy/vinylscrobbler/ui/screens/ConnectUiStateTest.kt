package dev.lsy.vinylscrobbler.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/** The table of the main button: where it leads and whether it can be tapped. */
class ConnectUiStateTest {

    private val connected = AccountUiState.Connected("t", "m")
    private val open = AccountUiState.Disconnected

    private fun check(state: ConnectUiState, toSearch: Boolean, canContinue: Boolean) {
        assertEquals("toSearch", toSearch, state.toSearch)
        assertEquals("canContinue", canContinue, state.canContinue)
    }

    @Test
    fun `nothing decided leads to the collection and stays locked`() {
        check(ConnectUiState(discogs = open, lastFm = open), toSearch = false, canContinue = false)
        check(ConnectUiState(discogs = open, lastFm = connected), toSearch = false, canContinue = false)
    }

    @Test
    fun `without discogs the search waits for last fm`() {
        check(ConnectUiState(discogs = open, lastFm = open, withoutDiscogs = true), toSearch = true, canContinue = false)
    }

    @Test
    fun `without discogs and with last fm the search opens`() {
        check(ConnectUiState(discogs = open, lastFm = connected, withoutDiscogs = true), toSearch = true, canContinue = true)
    }

    @Test
    fun `both accounts lead to the collection`() {
        check(ConnectUiState(discogs = connected, lastFm = connected), toSearch = false, canContinue = true)
    }

    @Test
    fun `a connected discogs account wins over an earlier choice`() {
        check(ConnectUiState(discogs = connected, lastFm = connected, withoutDiscogs = true), toSearch = false, canContinue = true)
        check(ConnectUiState(discogs = connected, lastFm = open, withoutDiscogs = true), toSearch = false, canContinue = false)
    }
}
