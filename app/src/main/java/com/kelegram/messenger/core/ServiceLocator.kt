package com.kelegram.messenger.core

import android.annotation.SuppressLint
import android.content.Context
import com.kelegram.messenger.data.local.AppDatabase
import com.kelegram.messenger.data.repository.MessengerRepository
import com.kelegram.messenger.data.settings.UserPreferences

/** Minimal manual dependency graph, initialized once from the Application. */
// Holds the application context only, so a static reference cannot leak an Activity.
@SuppressLint("StaticFieldLeak")
object ServiceLocator {

    private var repositoryInstance: MessengerRepository? = null
    private var preferencesInstance: UserPreferences? = null

    val repository: MessengerRepository
        get() = checkNotNull(repositoryInstance) { "ServiceLocator is not initialized" }

    val preferences: UserPreferences
        get() = checkNotNull(preferencesInstance) { "ServiceLocator is not initialized" }

    fun initialize(context: Context) {
        if (repositoryInstance != null) return
        val appContext = context.applicationContext
        repositoryInstance = MessengerRepository(appContext, AppDatabase.get(appContext))
        preferencesInstance = UserPreferences(appContext)
    }
}
