package com.kelegram.messenger.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Kind of a local conversation. */
enum class ChatType {
    CHAT,
    CHANNEL,
}

/** The single local owner profile stored on this device. */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: Long = OWNER_ID,
    val displayName: String,
    val phoneNumber: String,
    val username: String,
    val bio: String,
    val colorSeed: Int,
    val createdAt: Long,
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
)

/** A chat or channel. Every row is a local simulation. */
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
    val simulation: Boolean = true,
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
 * A message. The author name and color are snapshotted so history survives
 * persona edits and deletions.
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
    indices = [Index(value = ["chatId", "timestamp"])],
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
    val simulation: Boolean = true,
)
