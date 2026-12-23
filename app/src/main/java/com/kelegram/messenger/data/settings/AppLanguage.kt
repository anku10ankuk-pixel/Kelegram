package com.kelegram.messenger.data.settings

import androidx.annotation.StringRes
import com.kelegram.messenger.R
import java.util.Locale

/** UI languages supported by the app. Each language is named in its own language. */
enum class AppLanguage(val tag: String, @StringRes val labelRes: Int) {
    ENGLISH("en", R.string.language_name_en),
    UKRAINIAN("uk", R.string.language_name_uk),
    RUSSIAN("ru", R.string.language_name_ru),
    ;

    val locale: Locale
        get() = Locale.forLanguageTag(tag)

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: systemDefault()

        private fun systemDefault(): AppLanguage = when (Locale.getDefault().language) {
            UKRAINIAN.tag -> UKRAINIAN
            RUSSIAN.tag -> RUSSIAN
            else -> ENGLISH
        }
    }
}
