package com.kelegram.messenger.data.settings

import androidx.annotation.StringRes
import com.kelegram.messenger.R

/** The three Telegram-style palettes shipped with the app. */
enum class ThemeMode(@StringRes val labelRes: Int) {
    LIGHT(R.string.settings_theme_light),
    DARK(R.string.settings_theme_dark),
    NIGHT_BLUE(R.string.settings_theme_night_blue),
}
