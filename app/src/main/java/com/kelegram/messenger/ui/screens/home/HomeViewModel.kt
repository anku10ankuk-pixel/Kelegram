package com.kelegram.messenger.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.data.local.ChatSummary
import com.kelegram.messenger.data.local.ChatType
import com.kelegram.messenger.data.local.ProfileEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Folder tabs shown above the chat list. */
enum class ChatFolder { ALL, PERSONAL, CHANNELS, NEARBY }

data class HomeUiState(
    val profile: ProfileEntity? = null,
    val chats: List<ChatSummary> = emptyList(),
    val query: String = "",
    val folder: ChatFolder = ChatFolder.ALL,
    val onlinePeers: Set<String> = emptySet(),
    val p2pRunning: Boolean = false,
    val loading: Boolean = true,
)

class HomeViewModel : ViewModel() {

    private val repository = ServiceLocator.repository
    private val p2p = ServiceLocator.p2p
    private val query = MutableStateFlow("")
    private val folder = MutableStateFlow(ChatFolder.ALL)

    val state: StateFlow<HomeUiState> = combine(
        repository.profile,
        repository.chatSummaries,
        query,
        folder,
        combine(p2p.online, p2p.state) { online, p2pState -> online to p2pState.isRunning },
    ) { profile, chats, searchQuery, activeFolder, (online, running) ->
        HomeUiState(
            profile = profile,
            chats = chats.filter { chat ->
                matchesFolder(chat, activeFolder) && matchesQuery(chat, searchQuery)
            },
            query = searchQuery,
            folder = activeFolder,
            onlinePeers = online,
            p2pRunning = running,
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun selectFolder(value: ChatFolder) {
        folder.value = value
    }

    private fun matchesFolder(chat: ChatSummary, folder: ChatFolder): Boolean = when (folder) {
        ChatFolder.ALL -> true
        ChatFolder.PERSONAL -> chat.type == ChatType.CHAT && !chat.isP2P
        ChatFolder.CHANNELS -> chat.type == ChatType.CHANNEL
        ChatFolder.NEARBY -> chat.isP2P
    }

    private fun matchesQuery(chat: ChatSummary, searchQuery: String): Boolean {
        if (searchQuery.isBlank()) return true
        return chat.title.contains(searchQuery, ignoreCase = true) ||
            chat.lastMessageText?.contains(searchQuery, ignoreCase = true) == true
    }

    companion object {
        val Factory = viewModelFactory { initializer { HomeViewModel() } }
    }
}
