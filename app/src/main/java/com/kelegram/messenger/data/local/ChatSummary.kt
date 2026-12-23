package com.kelegram.messenger.data.local

/** Projection used by the chat list: a chat plus its last message and member count. */
data class ChatSummary(
    val id: Long,
    val title: String,
    val type: ChatType,
    val about: String,
    val colorSeed: Int,
    val createdAt: Long,
    val isPinned: Boolean,
    val isMuted: Boolean,
    val unreadCount: Int,
    val photoUri: String?,
    val isP2P: Boolean,
    val peerId: String?,
    val memberCount: Int,
    val lastMessageText: String?,
    val lastMessageAuthor: String?,
    val lastMessageAt: Long?,
    val lastMessageType: MessageType?,
    val lastMessageOutgoing: Boolean?,
)
