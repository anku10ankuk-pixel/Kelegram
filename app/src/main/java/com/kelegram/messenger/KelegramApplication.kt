package com.kelegram.messenger

import android.app.Application
import com.kelegram.messenger.core.ServiceLocator

class KelegramApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        ServiceLocator.initialize(this)
    }
}
