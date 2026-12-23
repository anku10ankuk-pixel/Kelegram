package com.kelegram.messenger.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Kind of a conversation. */
enum class ChatType {
    CHAT,
    CHANNEL,
}

/** Payload carried by a message. */
enum class MessageType {
    TEXT,
    PHOTO,
    VIDEO,
    FILE,
    VOICE,
    ROUNDEL,
}

/** Delivery state shown as ticks next to outgoing messages. */
enum class MessageStatus {
    SENDING,
    SENT,
    DELIVERED,
    READ,
}

/** The single owner profile stored on this device. */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: Long = OWNER_ID,
    val displayName: String,
    val phoneNumber: String,
    val username: String,
    val bio: String,
    val colorSeed: Int,
    val createdAt: Long,
    val photoUri: String? = null,
) {
    companion object {
        const val OWNER_ID = 1L
    }
}

/** A local identity that can author messages inside chats and channels. */
@Entity(tableName = "personas")
data class PersonaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val phoneNumber: String,
    val bio: String,
    val colorSeed: Int,
    val isOwner: Boolean = false,
    val createdAt: Long,
    val photoUri: String? = null,
)

/** A chat, channel or peer-to-peer conversation with a nearby device. */
@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val type: ChatType,
    val about: String,
    val colorSeed: Int,
    val createdAt: Long,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val unreadCount: Int = 0,
    val photoUri: String? = null,
    val isP2P: Boolean = false,
    val peerId: String? = null,
)

@Entity(
    tableName = "chat_members",
    primaryKeys = ["chatId", "personaId"],
    foreignKeys = [
        ForeignKey(
            entity = ChatEntity::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PersonaEntity::class,
            parentColumns = ["id"],
            childColumns = ["personaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("chatId"), Index("personaId")],
)
data class ChatMemberEntity(
    val chatId: Long,
    val personaId: Long,
    val joinedAt: Long,
)

/**
 * A message. Author details are snapshotted so history survives persona edits,
 * and reply targets are copied for the same reason.
 */
@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatEntity::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["chatId", "timestamp"]), Index("remoteId")],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val chatId: Long,
    val authorPersonaId: Long,
    val authorName: String,
    val authorColorSeed: Int,
    val text: String,
    val timestamp: Long,
    val isOutgoing: Boolean,
    val type: MessageType = MessageType.TEXT,
    val mediaUri: String? = null,
    val mediaMime: String? = null,
    val mediaName: String? = null,
    val mediaSize: Long = 0L,
    val durationMs: Long = 0L,
    val waveform: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val replyToId: Long? = null,
    val replyToAuthor: String? = null,
    val replyToText: String? = null,
    val status: MessageStatus = MessageStatus.SENT,
    val remoteId: String? = null,
)
