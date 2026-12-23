package com.kelegram.messenger.ui.navigation

object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val CHAT = "chat/{chatId}"
    const val NEW_CHAT = "new_chat/{channel}"
    const val SETTINGS = "settings"
    const val PERSONAS = "personas"
    const val EDIT_PROFILE = "edit_profile"
    const val ABOUT = "about"

    fun chat(chatId: Long): String = "chat/$chatId"

    fun newChat(isChannel: Boolean): String = "new_chat/$isChannel"
}
