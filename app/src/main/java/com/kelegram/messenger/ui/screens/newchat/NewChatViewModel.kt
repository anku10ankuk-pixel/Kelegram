package com.kelegram.messenger.ui.screens.newchat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.data.local.ChatType
import com.kelegram.messenger.data.local.PersonaEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NewChatUiState(
    val isChannel: Boolean = false,
    val title: String = "",
    val about: String = "",
    val personas: List<PersonaEntity> = emptyList(),
    val selectedIds: Set<Long> = emptySet(),
    val titleError: Boolean = false,
    val membersError: Boolean = false,
    val saving: Boolean = false,
    val createdChatId: Long? = null,
)

/** Creates a local chat or channel and picks the personas that take part in it. */
class NewChatViewModel(initialChannel: Boolean) : ViewModel() {

    private val repository = ServiceLocator.repository
    private val _state = MutableStateFlow(NewChatUiState(isChannel = initialChannel))
    val state: StateFlow<NewChatUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.personas.collect { personas ->
                _state.update { current ->
                    current.copy(
                        personas = personas,
                        selectedIds = current.selectedIds.intersect(
                            personas.map { it.id }.toSet(),
                        ),
                    )
                }
            }
        }
    }

    fun setChannel(isChannel: Boolean) {
        _state.update { it.copy(isChannel = isChannel) }
    }

    fun onTitleChange(value: String) {
        _state.update { it.copy(title = value, titleError = false) }
    }

    fun onAboutChange(value: String) {
        _state.update { it.copy(about = value) }
    }

    fun toggleMember(personaId: Long) {
        _state.update { current ->
            val selected = if (current.selectedIds.contains(personaId)) {
                current.selectedIds - personaId
            } else {
                current.selectedIds + personaId
            }
            current.copy(selectedIds = selected, membersError = false)
        }
    }

    fun addPersona(name: String, phone: String, bio: String) {
        viewModelScope.launch {
            val id = repository.createPersona(name, phone, bio)
            if (id > 0L) {
                _state.update { it.copy(selectedIds = it.selectedIds + id) }
            }
        }
    }

    fun create() {
        val current = _state.value
        val title = current.title.trim()
        if (title.isEmpty() || current.selectedIds.isEmpty() || current.saving) {
            _state.update {
                it.copy(
                    titleError = title.isEmpty(),
                    membersError = current.selectedIds.isEmpty(),
                )
            }
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val chatId = repository.createChat(
                title = title,
                type = if (current.isChannel) ChatType.CHANNEL else ChatType.CHAT,
                about = current.about,
                memberPersonaIds = current.selectedIds.toList(),
            )
            _state.update { it.copy(saving = false, createdChatId = chatId.takeIf { id -> id > 0L }) }
        }
    }

    companion object {
        fun factory(initialChannel: Boolean) = viewModelFactory {
            initializer { NewChatViewModel(initialChannel) }
        }
    }
}
