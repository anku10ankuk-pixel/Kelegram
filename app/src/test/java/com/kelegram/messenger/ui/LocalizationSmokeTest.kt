package com.kelegram.messenger.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.kelegram.messenger.data.settings.AppLanguage
import com.kelegram.messenger.util.withLocale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.compose.ui.platform.LocalContext
import androidx.test.core.app.ApplicationProvider

/** Ensures every shipped language resolves the core strings. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalizationSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun englishStringsResolve() {
        assertLabel(AppLanguage.ENGLISH, "New chat")
    }

    @Test
    fun ukrainianStringsResolve() {
        assertLabel(AppLanguage.UKRAINIAN, "Новий чат")
    }

    @Test
    fun russianStringsResolve() {
        assertLabel(AppLanguage.RUSSIAN, "Новый чат")
    }

    @Test
    fun virtualNumberGeneratorUsesRegionPrefix() {
        val base = ApplicationProvider.getApplicationContext<android.content.Context>()
        val localized = base.withLocale(AppLanguage.UKRAINIAN.locale)
        val number = com.kelegram.messenger.util.PhoneNumberGenerator.generate(
            com.kelegram.messenger.util.PhoneRegion.UKRAINE,
        )
        localized.getString(com.kelegram.messenger.R.string.virtual_number_title)
        assert(number.startsWith("+380")) { "Unexpected number: $number" }
    }

    private fun assertLabel(language: AppLanguage, expected: String) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val localized = context.withLocale(language.locale)
        val label = localized.getString(com.kelegram.messenger.R.string.action_new_chat)
        composeRule.setContent {
            Text(text = label)
        }
        composeRule.onNodeWithText(expected).assertExists()
    }
}
