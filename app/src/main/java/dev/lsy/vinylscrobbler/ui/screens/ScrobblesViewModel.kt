package dev.lsy.vinylscrobbler.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lsy.vinylscrobbler.data.repository.ScrobbleRepository
import dev.lsy.vinylscrobbler.domain.model.Scrobble
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class ScrobblesViewModel(repository: ScrobbleRepository) : ViewModel() {
    val scrobbles: StateFlow<List<Scrobble>> = repository.observeRecent()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
}
