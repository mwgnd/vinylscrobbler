package dev.lsy.vinylscrobbler.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.lsy.vinylscrobbler.appLocator
import dev.lsy.vinylscrobbler.di.ServiceLocator

@Composable
inline fun <reified T : ViewModel> vsViewModel(
    crossinline create: (ServiceLocator, SavedStateHandle) -> T,
): T {
    val locator = LocalContext.current.appLocator
    return viewModel(
        factory = viewModelFactory {
            initializer { create(locator, createSavedStateHandle()) }
        },
    )
}
