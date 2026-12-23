package com.kelegram.messenger.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** User facing settings stored locally with DataStore. */
data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val theme: ThemeMode = ThemeMode.LIGHT,
    val wallpaper: Wallpaper = Wallpaper.DOODLES,
)

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kelegram_settings",
)

class UserPreferences(private val context: Context) {

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            AppSettings(
                language = AppLanguage.fromTag(preferences[KEY_LANGUAGE]),
                theme = preferences[KEY_THEME]
                    ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
                    ?: ThemeMode.LIGHT,
                wallpaper = preferences[KEY_WALLPAPER]
                    ?.let { stored -> Wallpaper.entries.firstOrNull { it.name == stored } }
                    ?: Wallpaper.DOODLES,
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { preferences ->
            preferences[KEY_LANGUAGE] = language.tag
        }
    }

    suspend fun setTheme(theme: ThemeMode) {
        context.settingsDataStore.edit { preferences ->
            preferences[KEY_THEME] = theme.name
        }
    }

    suspend fun setWallpaper(wallpaper: Wallpaper) {
        context.settingsDataStore.edit { preferences ->
            preferences[KEY_WALLPAPER] = wallpaper.name
        }
    }

    private companion object {
        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_WALLPAPER = stringPreferencesKey("wallpaper")
    }
}
