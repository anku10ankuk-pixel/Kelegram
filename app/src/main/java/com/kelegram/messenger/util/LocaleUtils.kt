package com.kelegram.messenger.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Returns a context whose resources use [locale], which keeps string lookups in sync with the in-app switcher. */
fun Context.withLocale(locale: Locale): Context {
    val configuration = Configuration(resources.configuration)
    configuration.setLocale(locale)
    configuration.setLayoutDirection(locale)
    return createConfigurationContext(configuration)
}
