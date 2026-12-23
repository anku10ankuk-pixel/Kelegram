package com.kelegram.messenger.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.data.local.ProfileEntity
import com.kelegram.messenger.data.settings.AppLanguage
import com.kelegram.messenger.data.settings.AppSettings
import com.kelegram.messenger.data.settings.ThemeMode
import com.kelegram.messenger.data.settings.Wallpaper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel : ViewModel() {

    private val preferences = ServiceLocator.preferences
    private val repository = ServiceLocator.repository
    private val mediaStorage = ServiceLocator.mediaStorage

    val settings: StateFlow<AppSettings> = preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val profile: StateFlow<ProfileEntity?> = repository.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _dataCleared = MutableStateFlow(false)
    val dataCleared: StateFlow<Boolean> = _dataCleared.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferences.setLanguage(language) }
    }

    fun setTheme(theme: ThemeMode) {
        viewModelScope.launch { preferences.setTheme(theme) }
    }

    fun setWallpaper(wallpaper: Wallpaper) {
        viewModelScope.launch { preferences.setWallpaper(wallpaper) }
    }

    fun applyNumber(number: String) {
        viewModelScope.launch { repository.updatePhoneNumber(number) }
    }

    fun updateAvatar(uri: Uri) {
        viewModelScope.launch {
            val stored = runCatching { mediaStorage.import(uri) }.getOrNull() ?: return@launch
            repository.updateProfilePhoto(stored.path)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _dataCleared.value = true
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { SettingsViewModel() } }
    }
}
