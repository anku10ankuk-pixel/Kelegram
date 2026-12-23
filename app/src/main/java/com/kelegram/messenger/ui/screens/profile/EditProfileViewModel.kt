package com.kelegram.messenger.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditProfileUiState(
    val name: String = "",
    val username: String = "",
    val bio: String = "",
    val phone: String = "",
    val colorSeed: Int = 0,
    val nameError: Boolean = false,
    val loaded: Boolean = false,
    val saved: Boolean = false,
)

class EditProfileViewModel : ViewModel() {

    private val repository = ServiceLocator.repository
    private val _state = MutableStateFlow(EditProfileUiState())
    val state: StateFlow<EditProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.profile.first()?.let { profile ->
                _state.update {
                    it.copy(
                        name = profile.displayName,
                        username = profile.username,
                        bio = profile.bio,
                        phone = profile.phoneNumber,
                        colorSeed = profile.colorSeed,
                        loaded = true,
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _state.update { it.copy(name = value, nameError = false) }
    }

    fun onUsernameChange(value: String) {
        _state.update { it.copy(username = value) }
    }

    fun onBioChange(value: String) {
        _state.update { it.copy(bio = value) }
    }

    fun onPhoneChange(value: String) {
        _state.update { it.copy(phone = value) }
    }

    fun save() {
        val current = _state.value
        if (current.name.isBlank()) {
            _state.update { it.copy(nameError = true) }
            return
        }
        viewModelScope.launch {
            repository.updateProfile(
                displayName = current.name,
                username = current.username,
                bio = current.bio,
                phoneNumber = current.phone,
                photoUri = null,
            )
            _state.update { it.copy(saved = true) }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { EditProfileViewModel() } }
    }
}
