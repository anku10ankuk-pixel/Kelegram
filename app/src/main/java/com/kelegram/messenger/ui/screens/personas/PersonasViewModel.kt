package com.kelegram.messenger.ui.screens.personas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.data.local.PersonaEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PersonasViewModel : ViewModel() {

    private val repository = ServiceLocator.repository

    val personas: StateFlow<List<PersonaEntity>> = repository.personas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(name: String, phone: String, bio: String) {
        viewModelScope.launch { repository.createPersona(name, phone, bio) }
    }

    fun update(persona: PersonaEntity) {
        viewModelScope.launch { repository.updatePersona(persona) }
    }

    fun delete(personaId: Long) {
        viewModelScope.launch { repository.deletePersona(personaId) }
    }

    companion object {
        val Factory = viewModelFactory { initializer { PersonasViewModel() } }
    }
}
