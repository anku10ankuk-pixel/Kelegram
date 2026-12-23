package com.kelegram.messenger.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.data.settings.AppSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

enum class StartState {
    LOADING,
    NEED_PROFILE,
    READY,
}

/** Holds the persisted settings and decides the first screen of the app. */
class AppViewModel : ViewModel() {

    val settings: StateFlow<AppSettings?> = ServiceLocator.preferences.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val startState: StateFlow<StartState> = flow {
        val state = if (ServiceLocator.repository.hasProfile()) {
            StartState.READY
        } else {
            StartState.NEED_PROFILE
        }
        emit(state)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, StartState.LOADING)

    companion object {
        val Factory = viewModelFactory { initializer { AppViewModel() } }
    }
}
