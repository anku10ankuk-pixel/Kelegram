package com.kelegram.messenger.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.data.local.ChatSummary
import com.kelegram.messenger.data.local.ProfileEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val profile: ProfileEntity? = null,
    val chats: List<ChatSummary> = emptyList(),
    val query: String = "",
    val loading: Boolean = true,
)

class HomeViewModel : ViewModel() {

    private val repository = ServiceLocator.repository
    private val query = MutableStateFlow("")

    val state: StateFlow<HomeUiState> = combine(
        repository.profile,
        repository.chatSummaries,
        query,
    ) { profile, chats, searchQuery ->
        val filtered = if (searchQuery.isBlank()) {
            chats
        } else {
            chats.filter { chat ->
                chat.title.contains(searchQuery, ignoreCase = true) ||
                    chat.lastMessageText?.contains(searchQuery, ignoreCase = true) == true
            }
        }
        HomeUiState(
            profile = profile,
            chats = filtered,
            query = searchQuery,
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    companion object {
        val Factory = viewModelFactory { initializer { HomeViewModel() } }
    }
}
