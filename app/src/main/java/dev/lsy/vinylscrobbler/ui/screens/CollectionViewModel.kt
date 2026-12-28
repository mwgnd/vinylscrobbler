package dev.lsy.vinylscrobbler.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lsy.vinylscrobbler.data.repository.CollectionRepository
import dev.lsy.vinylscrobbler.data.repository.SettingsRepository
import dev.lsy.vinylscrobbler.domain.model.Record
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CollectionContent { LOADING, SYNC_FAILED, EMPTY, NO_MATCH, RECORDS }

data class CollectionUiState(
    val records: List<Record> = emptyList(),
    val query: String = "",
    val refreshing: Boolean = false,
    /** How the last sync ended, null while there was none. Cached records prove an earlier one. */
    val syncSucceeded: Boolean? = null,
    val demoMode: Boolean = false,
) {
    // Lazy: this is a data class, so an eager val would re-filter the whole collection on every
    // copy() — including ones that only flip `refreshing`.
    val filtered: List<Record> by lazy {
        if (query.isBlank()) records
        else records.filter { it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true) }
    }

    val totalCount: Int get() = records.size

    val content: CollectionContent
        get() = when {
            refreshing -> CollectionContent.LOADING
            filtered.isNotEmpty() -> CollectionContent.RECORDS
            records.isNotEmpty() -> CollectionContent.NO_MATCH
            syncSucceeded == null -> CollectionContent.LOADING
            syncSucceeded -> CollectionContent.EMPTY
            else -> CollectionContent.SYNC_FAILED
        }
}

class CollectionViewModel(
    private val repository: CollectionRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CollectionUiState())
    val state: StateFlow<CollectionUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCollection().collect { records ->
                _state.update {
                    it.copy(records = records, syncSucceeded = it.syncSucceeded ?: true.takeIf { records.isNotEmpty() })
                }
            }
        }
        viewModelScope.launch {
            if (repository.recordCount() == 0) refresh()
        }
        viewModelScope.launch {
            settings.demoMode.collect { demo -> _state.update { it.copy(demoMode = demo) } }
        }
    }

    fun setQuery(query: String) = _state.update { it.copy(query = query) }

    fun refresh() {
        if (_state.value.refreshing) return
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            val succeeded = repository.refresh().isSuccess
            delay(700)
            _state.update { it.copy(refreshing = false, syncSucceeded = succeeded) }
        }
    }
}
