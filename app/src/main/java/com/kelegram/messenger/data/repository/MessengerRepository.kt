package com.kelegram.messenger.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.kelegram.messenger.R
import com.kelegram.messenger.data.local.AppDatabase
import com.kelegram.messenger.data.local.ChatEntity
import com.kelegram.messenger.data.local.ChatMemberEntity
import com.kelegram.messenger.data.local.ChatSummary
import com.kelegram.messenger.data.local.ChatType
import com.kelegram.messenger.data.local.MessageEntity
import com.kelegram.messenger.data.local.MessageStatus
import com.kelegram.messenger.data.local.MessageType
import com.kelegram.messenger.data.local.PersonaEntity
import com.kelegram.messenger.data.local.ProfileEntity
import com.kelegram.messenger.data.settings.AppLanguage
import com.kelegram.messenger.media.MediaStorage
import com.kelegram.messenger.media.StoredMedia
import com.kelegram.messenger.util.AvatarPalette
import com.kelegram.messenger.util.withLocale
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for profiles, personas, chats and messages.
 * Everything is persisted in Room and only leaves the device when the user
 * explicitly sends it to a nearby peer.
 */
class MessengerRepository(
    private val appContext: Context,
    private val database: AppDatabase,
    private val mediaStorage: MediaStorage,
) {

    private val profileDao = database.profileDao()
    private val personaDao = database.personaDao()
    private val chatDao = database.chatDao()
    private val messageDao = database.messageDao()

    val profile: Flow<ProfileEntity?> = profileDao.observeProfile()
    val chatSummaries: Flow<List<ChatSummary>> = chatDao.observeSummaries()
    val personas: Flow<List<PersonaEntity>> = personaDao.observeAll()

    fun chat(chatId: Long): Flow<ChatEntity?> = chatDao.observeChat(chatId)

    fun chatByPeer(peerId: String): Flow<ChatEntity?> = chatDao.observeChatByPeer(peerId)

    fun messages(chatId: Long): Flow<List<MessageEntity>> = messageDao.observeForChat(chatId)

    fun members(chatId: Long): Flow<List<PersonaEntity>> = chatDao.observeMembers(chatId)

    suspend fun hasProfile(): Boolean = profileDao.getProfile() != null

    suspend fun getChat(chatId: Long): ChatEntity? = chatDao.getChat(chatId)

    suspend fun ownerPersona(): PersonaEntity? = personaDao.getOwner()

    suspend fun peerPersona(chatId: Long): PersonaEntity? = personaDao.peerForChat(chatId)

    /** Creates the owner profile, its persona and the first-run demo chats. */
    suspend fun createProfile(
        displayName: String,
        phoneNumber: String,
        language: AppLanguage,
    ) {
        val name = displayName.trim()
        if (name.isEmpty()) return
        val now = System.currentTimeMillis()
        val profile = ProfileEntity(
            displayName = name,
            phoneNumber = phoneNumber.trim(),
            username = usernameFrom(name),
            bio = "",
            colorSeed = Random.nextInt(AvatarPalette.size),
            createdAt = now,
        )
        database.withTransaction {
            profileDao.upsert(profile)
            val ownerId = personaDao.insert(
                PersonaEntity(
                    displayName = profile.displayName,
                    phoneNumber = profile.phoneNumber,
                    bio = profile.bio,
                    colorSeed = profile.colorSeed,
                    isOwner = true,
                    createdAt = now,
                ),
            )
            seedDemoContent(ownerId, profile.displayName, profile.colorSeed, language, now)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        phoneNumber: String,
        photoUri: String?,
    ) {
        val current = profileDao.getProfile() ?: return
        val name = displayName.trim()
        if (name.isEmpty()) return
        val updated = current.copy(
            displayName = name,
            username = username.trim(),
            bio = bio.trim(),
            phoneNumber = phoneNumber.trim(),
            photoUri = photoUri,
        )
        database.withTransaction {
            profileDao.upsert(updated)
            personaDao.getOwner()?.let { owner ->
                personaDao.update(
                    owner.copy(
                        displayName = updated.displayName,
                        phoneNumber = updated.phoneNumber,
                        bio = updated.bio,
                        photoUri = updated.photoUri,
                    ),
                )
            }
        }
    }

    suspend fun updateProfilePhoto(path: String?) {
        val current = profileDao.getProfile() ?: return
        database.withTransaction {
            profileDao.upsert(current.copy(photoUri = path))
            personaDao.getOwner()?.let { personaDao.update(it.copy(photoUri = path)) }
        }
    }

    suspend fun updatePhoneNumber(phoneNumber: String) {
        val current = profileDao.getProfile() ?: return
        val value = phoneNumber.trim()
        if (value.isEmpty()) return
        database.withTransaction {
            profileDao.upsert(current.copy(phoneNumber = value))
            personaDao.getOwner()?.let { owner ->
                personaDao.update(owner.copy(phoneNumber = value))
            }
        }
    }

    suspend fun createPersona(
        displayName: String,
        phoneNumber: String,
        bio: String,
        photoUri: String? = null,
    ): Long {
        val name = displayName.trim()
        if (name.isEmpty()) return 0L
        return personaDao.insert(
            PersonaEntity(
                displayName = name,
                phoneNumber = phoneNumber.trim(),
                bio = bio.trim(),
                colorSeed = Random.nextInt(AvatarPalette.size),
                isOwner = false,
                createdAt = System.currentTimeMillis(),
                photoUri = photoUri,
            ),
        )
    }

    suspend fun updatePersona(persona: PersonaEntity) {
        if (persona.displayName.isBlank()) return
        personaDao.update(persona.copy(displayName = persona.displayName.trim()))
    }

    suspend fun setPersonaPhoto(personaId: Long, path: String?) {
        val persona = personaDao.getById(personaId) ?: return
        personaDao.update(persona.copy(photoUri = path))
    }

    suspend fun deletePersona(personaId: Long) {
        personaDao.deleteById(personaId)
    }

    /** Creates a chat or channel and attaches the owner plus the selected personas. */
    suspend fun createChat(
        title: String,
        type: ChatType,
        about: String,
        memberPersonaIds: List<Long>,
        photoUri: String? = null,
    ): Long {
        val name = title.trim()
        if (name.isEmpty()) return 0L
        val now = System.currentTimeMillis()
        return database.withTransaction {
            val chatId = chatDao.insert(
                ChatEntity(
                    title = name,
                    type = type,
                    about = about.trim(),
                    colorSeed = Random.nextInt(AvatarPalette.size),
                    createdAt = now,
                    photoUri = photoUri,
                ),
            )
            val memberIds = (memberPersonaIds + listOfNotNull(personaDao.getOwner()?.id))
                .distinct()
            chatDao.insertMembers(memberIds.map { ChatMemberEntity(chatId, it, now) })
            chatId
        }
    }

    suspend fun sendText(
        chatId: Long,
        personaId: Long,
        text: String,
        replyTo: MessageEntity? = null,
        status: MessageStatus = MessageStatus.SENT,
        remoteId: String? = null,
    ): Long {
        val body = text.trim()
        if (body.isEmpty()) return 0L
        val persona = personaDao.getById(personaId) ?: return 0L
        return messageDao.insert(
            MessageEntity(
                chatId = chatId,
                authorPersonaId = persona.id,
                authorName = persona.displayName,
                authorColorSeed = persona.colorSeed,
                text = body,
                timestamp = System.currentTimeMillis(),
                isOutgoing = persona.isOwner,
                type = MessageType.TEXT,
                replyToId = replyTo?.id,
                replyToAuthor = replyTo?.authorName,
                replyToText = replyTo?.previewText(),
                status = if (persona.isOwner) status else MessageStatus.SENT,
                remoteId = remoteId,
            ),
        )
    }

    suspend fun sendAttachment(
        chatId: Long,
        personaId: Long,
        type: MessageType,
        media: StoredMedia,
        caption: String = "",
        durationMs: Long = 0L,
        waveform: String? = null,
        width: Int = 0,
        height: Int = 0,
        replyTo: MessageEntity? = null,
        status: MessageStatus = MessageStatus.SENT,
        remoteId: String? = null,
    ): Long {
        val persona = personaDao.getById(personaId) ?: return 0L
        return messageDao.insert(
            MessageEntity(
                chatId = chatId,
                authorPersonaId = persona.id,
                authorName = persona.displayName,
                authorColorSeed = persona.colorSeed,
                text = caption.trim(),
                timestamp = System.currentTimeMillis(),
                isOutgoing = persona.isOwner,
                type = type,
                mediaUri = media.path,
                mediaMime = media.mime,
                mediaName = media.name,
                mediaSize = media.size,
                durationMs = durationMs,
                waveform = waveform,
                width = width,
                height = height,
                replyToId = replyTo?.id,
                replyToAuthor = replyTo?.authorName,
                replyToText = replyTo?.previewText(),
                status = if (persona.isOwner) status else MessageStatus.SENT,
                remoteId = remoteId,
            ),
        )
    }

    /**
     * Returns the conversation with a nearby peer, creating it (and a persona
     * that represents the peer) on first contact.
     */
    suspend fun ensurePeerChat(peerId: String, title: String, colorSeed: Int): Long {
        chatDao.getChatByPeer(peerId)?.let { existing ->
            if (existing.title != title) chatDao.rename(existing.id, title)
            return existing.id
        }
        val now = System.currentTimeMillis()
        return database.withTransaction {
            val chatId = chatDao.insert(
                ChatEntity(
                    title = title,
                    type = ChatType.CHAT,
                    about = "",
                    colorSeed = colorSeed,
                    createdAt = now,
                    isP2P = true,
                    peerId = peerId,
                ),
            )
            val owner = personaDao.getOwner()
            val peerPersonaId = personaDao.insert(
                PersonaEntity(
                    displayName = title,
                    phoneNumber = "",
                    bio = "",
                    colorSeed = colorSeed,
                    isOwner = false,
                    createdAt = now,
                ),
            )
            chatDao.insertMembers(
                listOfNotNull(owner?.id, peerPersonaId).map {
                    ChatMemberEntity(chatId, it, now)
                },
            )
            chatId
        }
    }

    suspend fun receivePeerMessage(
        chatId: Long,
        peerName: String,
        colorSeed: Int,
        type: MessageType,
        text: String,
        media: StoredMedia?,
        durationMs: Long,
        waveform: String?,
        width: Int,
        height: Int,
        remoteId: String,
        timestamp: Long = System.currentTimeMillis(),
    ): Long {
        val personaId = personaForPeer(chatId, peerName, colorSeed)
        val messageId = messageDao.insert(
            MessageEntity(
                chatId = chatId,
                authorPersonaId = personaId,
                authorName = peerName,
                authorColorSeed = colorSeed,
                text = text,
                timestamp = timestamp,
                isOutgoing = false,
                type = type,
                mediaUri = media?.path,
                mediaMime = media?.mime,
                mediaName = media?.name,
                mediaSize = media?.size ?: 0L,
                durationMs = durationMs,
                waveform = waveform,
                width = width,
                height = height,
                status = MessageStatus.SENT,
                remoteId = remoteId,
            ),
        )
        chatDao.incrementUnread(chatId)
        return messageId
    }

    private suspend fun personaForPeer(chatId: Long, peerName: String, colorSeed: Int): Long {
        personaDao.peerForChat(chatId)?.let { return it.id }
        val newId = personaDao.insert(
            PersonaEntity(
                displayName = peerName,
                phoneNumber = "",
                bio = "",
                colorSeed = colorSeed,
                isOwner = false,
                createdAt = System.currentTimeMillis(),
            ),
        )
        chatDao.insertMembers(
            listOf(ChatMemberEntity(chatId, newId, System.currentTimeMillis())),
        )
        return newId
    }

    suspend fun attachMedia(messageId: Long, path: String, size: Long) {
        messageDao.attachMedia(messageId, path, size)
    }

    suspend fun updateStatus(messageId: Long, status: MessageStatus) {
        messageDao.updateStatus(messageId, status)
    }

    suspend fun updateStatusByRemoteId(remoteId: String, status: MessageStatus) {
        messageDao.updateStatusByRemoteId(remoteId, status)
    }

    suspend fun incrementUnread(chatId: Long) {
        chatDao.incrementUnread(chatId)
    }

    suspend fun setChatPhoto(chatId: Long, path: String?) {
        chatDao.setPhoto(chatId, path)
    }

    suspend fun lastMessage(chatId: Long): MessageEntity? = messageDao.lastMessage(chatId)

    /** Clears the unread counter and turns every tick into a read receipt. */
    suspend fun markChatRead(chatId: Long) {
        chatDao.markRead(chatId)
        messageDao.updateOutgoingStatus(chatId, MessageStatus.READ)
    }

    suspend fun clearHistory(chatId: Long) {
        messageDao.clearForChat(chatId)
        chatDao.markRead(chatId)
    }

    suspend fun deleteChat(chatId: Long) {
        chatDao.deleteById(chatId)
    }

    suspend fun clearAllData() {
        database.withTransaction {
            messageDao.clear()
            chatDao.clear()
            personaDao.clear()
            profileDao.clear()
        }
    }

    private fun usernameFrom(name: String): String {
        val base = name.lowercase().filter { it.isLetterOrDigit() || it == '_' }
        return base.ifBlank { "user" + Random.nextInt(1000, 10_000) }
    }

    private fun MessageEntity.previewText(): String = when (type) {
        MessageType.TEXT -> text
        MessageType.PHOTO -> "Photo"
        MessageType.VIDEO -> "Video"
        MessageType.VOICE -> "Voice message"
        MessageType.ROUNDEL -> "Video message"
        MessageType.FILE -> mediaName ?: "File"
    }

    private suspend fun seedDemoContent(
        ownerId: Long,
        ownerName: String,
        ownerColorSeed: Int,
        language: AppLanguage,
        now: Long,
    ) {
        val res = appContext.withLocale(language.locale)
        val hour = 3_600_000L

        val alexId = personaDao.insert(
            seedPersona("Alex Rivera", "+1 (415) 555-0134", res.getString(R.string.seed_bio_developer), 5, now),
        )
        val olenaId = personaDao.insert(
            seedPersona("Olena Kovalenko", "+380 67 555 0142", res.getString(R.string.seed_bio_designer), 0, now),
        )
        val dmytroId = personaDao.insert(
            seedPersona("Dmytro Shevchenko", "+380 63 555 0178", res.getString(R.string.seed_bio_manager), 3, now),
        )

        val designChat = chatDao.insert(
            ChatEntity(
                title = res.getString(R.string.seed_chat_design),
                type = ChatType.CHAT,
                about = res.getString(R.string.seed_chat_design_about),
                colorSeed = 4,
                createdAt = now - 26 * hour,
                unreadCount = 2,
            ),
        )
        chatDao.insertMembers(
            listOf(ownerId, alexId, olenaId, dmytroId).map { ChatMemberEntity(designChat, it, now) },
        )
        messageDao.insertAll(
            listOf(
                seedMessage(designChat, olenaId, "Olena Kovalenko", 0, res.getString(R.string.seed_msg_design_1), now - 25 * hour),
                seedMessage(designChat, ownerId, ownerName, ownerColorSeed, res.getString(R.string.seed_msg_design_2), now - 24 * hour, true, MessageStatus.READ),
                seedMessage(designChat, dmytroId, "Dmytro Shevchenko", 3, res.getString(R.string.seed_msg_design_3), now - 23 * hour),
                seedMessage(designChat, olenaId, "Olena Kovalenko", 0, res.getString(R.string.seed_msg_design_4), now - 2 * hour),
            ),
        )

        val channelId = chatDao.insert(
            ChatEntity(
                title = res.getString(R.string.seed_channel_title),
                type = ChatType.CHANNEL,
                about = res.getString(R.string.seed_channel_about),
                colorSeed = 6,
                createdAt = now - 50 * hour,
                isPinned = true,
                unreadCount = 1,
            ),
        )
        chatDao.insertMembers(
            listOf(ownerId, olenaId, alexId).map { ChatMemberEntity(channelId, it, now) },
        )
        messageDao.insertAll(
            listOf(
                seedMessage(channelId, olenaId, "Olena Kovalenko", 0, res.getString(R.string.seed_msg_channel_1), now - 49 * hour),
                seedMessage(channelId, alexId, "Alex Rivera", 5, res.getString(R.string.seed_msg_channel_2), now - 6 * hour),
            ),
        )

        val directChat = chatDao.insert(
            ChatEntity(
                title = "Alex Rivera",
                type = ChatType.CHAT,
                about = res.getString(R.string.seed_chat_alex_about),
                colorSeed = 5,
                createdAt = now - 4 * hour,
            ),
        )
        chatDao.insertMembers(
            listOf(ownerId, alexId).map { ChatMemberEntity(directChat, it, now) },
        )
        messageDao.insertAll(
            listOf(
                seedMessage(directChat, alexId, "Alex Rivera", 5, res.getString(R.string.seed_msg_alex_1), now - 4 * hour),
                seedMessage(directChat, ownerId, ownerName, ownerColorSeed, res.getString(R.string.seed_msg_alex_2), now - 3 * hour, true, MessageStatus.READ),
            ),
        )
    }

    private fun seedPersona(name: String, phone: String, bio: String, seed: Int, now: Long) =
        PersonaEntity(
            displayName = name,
            phoneNumber = phone,
            bio = bio,
            colorSeed = seed,
            createdAt = now,
        )

    private fun seedMessage(
        chatId: Long,
        personaId: Long,
        authorName: String,
        colorSeed: Int,
        text: String,
        timestamp: Long,
        outgoing: Boolean = false,
        status: MessageStatus = MessageStatus.SENT,
    ) = MessageEntity(
        chatId = chatId,
        authorPersonaId = personaId,
        authorName = authorName,
        authorColorSeed = colorSeed,
        text = text,
        timestamp = timestamp,
        isOutgoing = outgoing,
        status = status,
    )
}
