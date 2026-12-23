package com.kelegram.messenger.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {

    @Query("SELECT * FROM profiles WHERE id = ${ProfileEntity.OWNER_ID} LIMIT 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE id = ${ProfileEntity.OWNER_ID} LIMIT 1")
    suspend fun getProfile(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Query("DELETE FROM profiles")
    suspend fun clear()
}

@Dao
interface PersonaDao {

    @Query("SELECT * FROM personas ORDER BY isOwner DESC, displayName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<PersonaEntity>>

    @Query("SELECT * FROM personas ORDER BY isOwner DESC, displayName COLLATE NOCASE ASC")
    suspend fun getAll(): List<PersonaEntity>

    @Query("SELECT * FROM personas WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PersonaEntity?

    @Query("SELECT * FROM personas WHERE isOwner = 1 LIMIT 1")
    suspend fun getOwner(): PersonaEntity?

    @Query(
        """
        SELECT p.* FROM personas p
        INNER JOIN chat_members cm ON cm.personaId = p.id
        WHERE cm.chatId = :chatId AND p.isOwner = 0
        LIMIT 1
        """,
    )
    suspend fun peerForChat(chatId: Long): PersonaEntity?

    @Insert
    suspend fun insert(persona: PersonaEntity): Long

    @Update
    suspend fun update(persona: PersonaEntity)

    @Query("DELETE FROM personas WHERE id = :id AND isOwner = 0")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM personas")
    suspend fun clear()
}

@Dao
interface ChatDao {

    @Query(
        """
        SELECT c.id AS id,
               c.title AS title,
               c.type AS type,
               c.about AS about,
               c.colorSeed AS colorSeed,
               c.createdAt AS createdAt,
               c.isPinned AS isPinned,
               c.isMuted AS isMuted,
               c.unreadCount AS unreadCount,
               c.photoUri AS photoUri,
               c.isP2P AS isP2P,
               c.peerId AS peerId,
               (SELECT COUNT(*) FROM chat_members cm WHERE cm.chatId = c.id) AS memberCount,
               m.text AS lastMessageText,
               m.authorName AS lastMessageAuthor,
               m.timestamp AS lastMessageAt,
               m.type AS lastMessageType,
               m.isOutgoing AS lastMessageOutgoing
        FROM chats c
        LEFT JOIN messages m ON m.id = (
            SELECT id FROM messages WHERE chatId = c.id ORDER BY timestamp DESC, id DESC LIMIT 1
        )
        ORDER BY c.isPinned DESC, COALESCE(m.timestamp, c.createdAt) DESC
        """,
    )
    fun observeSummaries(): Flow<List<ChatSummary>>

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    fun observeChat(chatId: Long): Flow<ChatEntity?>

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    suspend fun getChat(chatId: Long): ChatEntity?

    @Query("SELECT * FROM chats WHERE peerId = :peerId LIMIT 1")
    suspend fun getChatByPeer(peerId: String): ChatEntity?

    @Query("SELECT * FROM chats WHERE peerId = :peerId LIMIT 1")
    fun observeChatByPeer(peerId: String): Flow<ChatEntity?>

    @Insert
    suspend fun insert(chat: ChatEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMembers(members: List<ChatMemberEntity>)

    @Query(
        """
        SELECT p.* FROM personas p
        INNER JOIN chat_members cm ON cm.personaId = p.id
        WHERE cm.chatId = :chatId
        ORDER BY p.isOwner DESC, p.displayName COLLATE NOCASE ASC
        """,
    )
    fun observeMembers(chatId: Long): Flow<List<PersonaEntity>>

    @Query("UPDATE chats SET unreadCount = 0 WHERE id = :chatId")
    suspend fun markRead(chatId: Long)

    @Query("UPDATE chats SET unreadCount = unreadCount + 1 WHERE id = :chatId")
    suspend fun incrementUnread(chatId: Long)

    @Query("UPDATE chats SET title = :title WHERE id = :chatId")
    suspend fun rename(chatId: Long, title: String)

    @Query("UPDATE chats SET photoUri = :photoUri WHERE id = :chatId")
    suspend fun setPhoto(chatId: Long, photoUri: String?)

    @Query("DELETE FROM chats WHERE id = :chatId")
    suspend fun deleteById(chatId: Long)

    @Query("DELETE FROM chats")
    suspend fun clear()
}

@Dao
interface MessageDao {

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY timestamp ASC, id ASC")
    fun observeForChat(chatId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun lastMessage(chatId: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: String): MessageEntity?

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Insert
    suspend fun insertAll(messages: List<MessageEntity>)

    @Query("UPDATE messages SET status = :status WHERE id = :messageId")
    suspend fun updateStatus(messageId: Long, status: MessageStatus)

    @Query("UPDATE messages SET status = :status WHERE remoteId = :remoteId")
    suspend fun updateStatusByRemoteId(remoteId: String, status: MessageStatus)

    @Query(
        "UPDATE messages SET status = :status " +
            "WHERE chatId = :chatId AND isOutgoing = 1 AND status != 'READ'",
    )
    suspend fun updateOutgoingStatus(chatId: Long, status: MessageStatus)

    @Query("UPDATE messages SET mediaUri = :uri, mediaSize = :size WHERE id = :messageId")
    suspend fun attachMedia(messageId: Long, uri: String, size: Long)

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun clearForChat(chatId: Long)

    @Query("DELETE FROM messages")
    suspend fun clear()
}
