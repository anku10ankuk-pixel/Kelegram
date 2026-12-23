package com.kelegram.messenger.ui.screens.nearby

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.p2p.P2PState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NearbyViewModel : ViewModel() {

    private val p2p = ServiceLocator.p2p
    private val repository = ServiceLocator.repository

    val state: StateFlow<P2PState> = p2p.state

    private val _openedChat = MutableStateFlow<Long?>(null)
    val openedChat: StateFlow<Long?> = _openedChat.asStateFlow()

    fun start(profileName: String) {
        p2p.start(Build.MODEL ?: "Kelegram device", profileName)
    }

    fun stop() {
        p2p.stop()
    }

    fun connect(endpointId: String) {
        p2p.connect(endpointId)
    }

    fun openChat(endpointId: String, name: String) {
        viewModelScope.launch {
            val seed = (name.hashCode() and 0x7fffffff) % com.kelegram.messenger.util.AvatarPalette.size
            _openedChat.value = repository.ensurePeerChat(endpointId, name, seed)
        }
    }

    fun consumeOpenedChat() {
        _openedChat.value = null
    }

    companion object {
        val Factory = viewModelFactory { initializer { NearbyViewModel() } }
    }
}
