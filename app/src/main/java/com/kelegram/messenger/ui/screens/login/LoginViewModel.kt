package com.kelegram.messenger.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.util.PhoneNumberGenerator
import com.kelegram.messenger.util.PhoneRegion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val name: String = "",
    val phone: String = PhoneNumberGenerator.generate(PhoneRegion.UKRAINE),
    val region: PhoneRegion = PhoneRegion.UKRAINE,
    val nameError: Boolean = false,
    val phoneError: Boolean = false,
    val isSaving: Boolean = false,
    val completed: Boolean = false,
)

class LoginViewModel : ViewModel() {

    private val repository = ServiceLocator.repository
    private val preferences = ServiceLocator.preferences

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onNameChange(value: String) {
        _state.update { it.copy(name = value, nameError = false) }
    }

    fun onPhoneChange(value: String) {
        _state.update { it.copy(phone = value, phoneError = false) }
    }

    fun onRegionSelected(region: PhoneRegion) {
        _state.update {
            it.copy(region = region, phone = PhoneNumberGenerator.generate(region), phoneError = false)
        }
    }

    fun regenerateNumber() {
        _state.update {
            it.copy(phone = PhoneNumberGenerator.generate(it.region), phoneError = false)
        }
    }

    fun submit() {
        val current = _state.value
        val name = current.name.trim()
        val phone = current.phone.trim()
        if (name.isEmpty() || phone.isEmpty()) {
            _state.update { it.copy(nameError = name.isEmpty(), phoneError = phone.isEmpty()) }
            return
        }
        if (current.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val language = preferences.settings.first().language
            repository.createProfile(displayName = name, phoneNumber = phone, language = language)
            _state.update { it.copy(isSaving = false, completed = true) }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { LoginViewModel() } }
    }
}
