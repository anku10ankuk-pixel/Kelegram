package com.kelegram.messenger.data.settings

import androidx.annotation.StringRes
import com.kelegram.messenger.R

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.settings_theme_system),
    LIGHT(R.string.settings_theme_light),
    DARK(R.string.settings_theme_dark),
}
