package com.kelegram.messenger.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.kelegram.messenger.R
import com.kelegram.messenger.ui.components.SimulationBadge
import com.kelegram.messenger.ui.theme.KelegramTheme
import com.kelegram.messenger.util.withLocale
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Verifies that the in-app locale override drives every string lookup. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalizationSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setLocalizedContent(locale: Locale) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val localized = context.withLocale(locale)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalConfiguration provides localized.resources.configuration,
            ) {
                KelegramTheme(darkTheme = false) {
                    Column {
                        Text(text = stringResource(R.string.badge_simulation))
                        Text(text = stringResource(R.string.login_title))
                        SimulationBadge()
                    }
                }
            }
        }
    }

    @Test
    fun englishStringsAreResolved() {
        setLocalizedContent(Locale.forLanguageTag("en"))
        composeRule.onNodeWithText("Welcome to Kelegram").assertIsDisplayed()
    }

    @Test
    fun ukrainianStringsAreResolved() {
        setLocalizedContent(Locale.forLanguageTag("uk"))
        composeRule.onNodeWithText("Вітаємо в Kelegram").assertIsDisplayed()
        // Both the plain label and the SimulationBadge use the Ukrainian word for "simulation".
        composeRule.onAllNodesWithText("Підробка", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun russianStringsAreResolved() {
        setLocalizedContent(Locale.forLanguageTag("ru"))
        composeRule.onNodeWithText("Добро пожаловать в Kelegram").assertIsDisplayed()
    }
}
