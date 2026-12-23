package com.kelegram.messenger.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelegram.messenger.R
import com.kelegram.messenger.data.settings.AppSettings
import com.kelegram.messenger.data.settings.ThemeMode
import com.kelegram.messenger.ui.navigation.KelegramNavHost
import com.kelegram.messenger.ui.navigation.Routes
import com.kelegram.messenger.ui.screens.AppViewModel
import com.kelegram.messenger.ui.screens.StartState
import com.kelegram.messenger.ui.theme.KelegramTheme
import com.kelegram.messenger.util.withLocale

/**
 * App root. Provides the localized context so the in-app language switcher
 * applies instantly, and picks the start screen from the stored profile.
 */
@Composable
fun KelegramRoot(activity: ComponentActivity) {
    val appViewModel: AppViewModel = viewModel(factory = AppViewModel.Factory)
    val settingsState by appViewModel.settings.collectAsStateWithLifecycle()
    val startState by appViewModel.startState.collectAsStateWithLifecycle()

    val settings = settingsState ?: AppSettings()
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (settings.theme) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val locale = settings.language.locale
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, locale) { baseContext.withLocale(locale) }

    LaunchedEffect(darkTheme) {
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
    ) {
        KelegramTheme(darkTheme = darkTheme) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                when (startState) {
                    StartState.LOADING -> SplashScreen()
                    StartState.NEED_PROFILE -> KelegramNavHost(startDestination = Routes.LOGIN)
                    StartState.READY -> KelegramNavHost(startDestination = Routes.HOME)
                }
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}
