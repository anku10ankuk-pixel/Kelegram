package com.kelegram.messenger.data.local

import androidx.room.TypeConverter

class Converters {

    @TypeConverter
    fun fromChatType(type: ChatType): String = type.name

    @TypeConverter
    fun toChatType(value: String): ChatType =
        ChatType.entries.firstOrNull { it.name == value } ?: ChatType.CHAT
}
