package dev.lsy.vinylscrobbler.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lsy.vinylscrobbler.data.repository.RecordSearch
import dev.lsy.vinylscrobbler.data.repository.SearchException
import dev.lsy.vinylscrobbler.data.repository.SearchFailure
import dev.lsy.vinylscrobbler.domain.model.SearchHit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SearchPhase {
    data object Idle : SearchPhase
    data object Loading : SearchPhase
    data object Results : SearchPhase
    data class Failed(val failure: SearchFailure) : SearchPhase
}

/** The button below the hits that looks for further albums. */
enum class MoreState { HIDDEN, AVAILABLE, LOADING, FAILED }

data class SearchUiState(
    val query: String = "",
    val hits: List<SearchHit> = emptyList(),
    val phase: SearchPhase = SearchPhase.Idle,
    val more: MoreState = MoreState.HIDDEN,
)

class SearchViewModel(private val search: RecordSearch) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    /** The query the current phase and hits belong to. */
    private var searched = ""
    private var running: Job? = null

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
        val wanted = query.trim()
        if (wanted == searched) return
        searched = wanted
        start(pauseMillis = TYPING_PAUSE_MS)
    }

    fun retry() = start(pauseMillis = 0)

    private fun start(pauseMillis: Long) {
        running?.cancel()
        val query = searched
        if (query.length < MIN_QUERY_LENGTH) {
            _state.update { SearchUiState(query = it.query) }
            return
        }
        _state.update { SearchUiState(query = it.query, phase = SearchPhase.Loading) }
        running = viewModelScope.launch {
            delay(pauseMillis)
            val result = search.records(query)
            // An answer can still arrive after the user typed on; it must not replace newer hits.
            ensureActive()
            _state.update { state ->
                result.fold(
                    onSuccess = {
                        val more = if (it.complete) MoreState.HIDDEN else MoreState.AVAILABLE
                        state.copy(hits = it.hits, phase = SearchPhase.Results, more = more)
                    },
                    onFailure = { state.copy(phase = SearchPhase.Failed(it.searchFailure())) },
                )
            }
        }
    }

    fun loadMore() {
        val more = _state.value.more
        if (more != MoreState.AVAILABLE && more != MoreState.FAILED) return
        _state.update { it.copy(more = MoreState.LOADING) }
        val query = searched
        running = viewModelScope.launch {
            val result = search.moreAlbums(query)
            ensureActive()
            _state.update { state ->
                result.fold(
                    onSuccess = { state.copy(hits = (state.hits + it).distinctBy(SearchHit::key), more = MoreState.HIDDEN) },
                    onFailure = { state.copy(more = MoreState.FAILED) },
                )
            }
        }
    }

    private fun Throwable.searchFailure() = (this as? SearchException)?.failure ?: SearchFailure.OTHER

    private companion object {
        const val MIN_QUERY_LENGTH = 2
        const val TYPING_PAUSE_MS = 500L
    }
}
