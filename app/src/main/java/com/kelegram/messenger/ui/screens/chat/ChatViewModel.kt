package com.kelegram.messenger.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.data.local.ChatEntity
import com.kelegram.messenger.data.local.MessageEntity
import com.kelegram.messenger.data.local.PersonaEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatUiState(
    val chat: ChatEntity? = null,
    val messages: List<MessageEntity> = emptyList(),
    val members: List<PersonaEntity> = emptyList(),
    val sender: PersonaEntity? = null,
    val draft: String = "",
    val loading: Boolean = true,
)

/** Drives a single conversation, including switching the persona that sends messages. */
class ChatViewModel(private val chatId: Long) : ViewModel() {

    private val repository = ServiceLocator.repository
    private val draft = MutableStateFlow("")
    private val selectedSenderId = MutableStateFlow<Long?>(null)
    private val _deleted = MutableStateFlow(false)

    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    val state: StateFlow<ChatUiState> = combine(
        repository.chat(chatId),
        repository.messages(chatId),
        repository.members(chatId),
        draft,
        selectedSenderId,
    ) { chat, messages, members, draftText, senderId ->
        val sender = members.firstOrNull { it.id == senderId }
            ?: members.firstOrNull { it.isOwner }
            ?: members.firstOrNull()
        ChatUiState(
            chat = chat,
            messages = messages,
            members = members,
            sender = sender,
            draft = draftText,
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatUiState())

    init {
        viewModelScope.launch { repository.markRead(chatId) }
    }

    fun onDraftChange(value: String) {
        draft.value = value
    }

    fun selectSender(personaId: Long) {
        selectedSenderId.value = personaId
    }

    fun send() {
        val text = draft.value
        val sender = state.value.sender ?: return
        if (text.isBlank()) return
        draft.value = ""
        viewModelScope.launch { repository.sendMessage(chatId, sender.id, text) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory(chatId) }
    }

    fun deleteChat() {
        viewModelScope.launch {
            repository.deleteChat(chatId)
            _deleted.value = true
        }
    }

    companion object {
        fun factory(chatId: Long) = viewModelFactory {
            initializer { ChatViewModel(chatId) }
        }
    }
}
