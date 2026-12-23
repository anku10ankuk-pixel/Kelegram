package com.kelegram.messenger.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.kelegram.messenger.data.settings.AppSettings

/** Current settings, available to every screen for theming and wallpapers. */
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }
