package com.kelegram.messenger.data.local

import androidx.room.TypeConverter

class Converters {

    @TypeConverter
    fun fromChatType(type: ChatType): String = type.name

    @TypeConverter
    fun toChatType(value: String): ChatType =
        ChatType.entries.firstOrNull { it.name == value } ?: ChatType.CHAT

    @TypeConverter
    fun fromMessageType(type: MessageType): String = type.name

    @TypeConverter
    fun toMessageType(value: String): MessageType =
        MessageType.entries.firstOrNull { it.name == value } ?: MessageType.TEXT

    @TypeConverter
    fun fromMessageStatus(status: MessageStatus): String = status.name

    @TypeConverter
    fun toMessageStatus(value: String): MessageStatus =
        MessageStatus.entries.firstOrNull { it.name == value } ?: MessageStatus.SENT
}
