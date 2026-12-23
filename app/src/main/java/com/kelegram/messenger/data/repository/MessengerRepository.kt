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
import com.kelegram.messenger.data.local.PersonaEntity
import com.kelegram.messenger.data.local.ProfileEntity
import com.kelegram.messenger.data.settings.AppLanguage
import com.kelegram.messenger.util.AvatarPalette
import com.kelegram.messenger.util.withLocale
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for local profiles, personas, chats and messages.
 * Everything is persisted in Room and never leaves the device.
 */
class MessengerRepository(
    private val appContext: Context,
    private val database: AppDatabase,
) {

    private val profileDao = database.profileDao()
    private val personaDao = database.personaDao()
    private val chatDao = database.chatDao()
    private val messageDao = database.messageDao()

    val profile: Flow<ProfileEntity?> = profileDao.observeProfile()
    val chatSummaries: Flow<List<ChatSummary>> = chatDao.observeSummaries()
    val personas: Flow<List<PersonaEntity>> = personaDao.observeAll()

    fun chat(chatId: Long): Flow<ChatEntity?> = chatDao.observeChat(chatId)

    fun messages(chatId: Long): Flow<List<MessageEntity>> = messageDao.observeForChat(chatId)

    fun members(chatId: Long): Flow<List<PersonaEntity>> = chatDao.observeMembers(chatId)

    suspend fun hasProfile(): Boolean = profileDao.getProfile() != null

    /**
     * Creates the owner profile, its persona and the localized demo content
     * that shows the simulation badge on first launch.
     */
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
    ) {
        val current = profileDao.getProfile() ?: return
        val name = displayName.trim()
        if (name.isEmpty()) return
        val updated = current.copy(
            displayName = name,
            username = username.trim(),
            bio = bio.trim(),
            phoneNumber = phoneNumber.trim(),
        )
        database.withTransaction {
            profileDao.upsert(updated)
            personaDao.getOwner()?.let { owner ->
                personaDao.update(
                    owner.copy(
                        displayName = updated.displayName,
                        phoneNumber = updated.phoneNumber,
                        bio = updated.bio,
                    ),
                )
            }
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
            ),
        )
    }

    suspend fun updatePersona(persona: PersonaEntity) {
        if (persona.displayName.isBlank()) return
        personaDao.update(persona.copy(displayName = persona.displayName.trim()))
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
                    simulation = true,
                ),
            )
            val memberIds = (memberPersonaIds + listOfNotNull(personaDao.getOwner()?.id))
                .distinct()
            chatDao.insertMembers(memberIds.map { ChatMemberEntity(chatId, it, now) })
            chatId
        }
    }

    suspend fun sendMessage(chatId: Long, personaId: Long, text: String) {
        val body = text.trim()
        if (body.isEmpty()) return
        val persona = personaDao.getById(personaId) ?: return
        messageDao.insert(
            MessageEntity(
                chatId = chatId,
                authorPersonaId = persona.id,
                authorName = persona.displayName,
                authorColorSeed = persona.colorSeed,
                text = body,
                timestamp = System.currentTimeMillis(),
                isOutgoing = persona.isOwner,
                simulation = true,
            ),
        )
    }

    suspend fun markRead(chatId: Long) {
        chatDao.markRead(chatId)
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

    private suspend fun seedDemoContent(
        ownerId: Long,
        ownerName: String,
        ownerColorSeed: Int,
        language: AppLanguage,
        now: Long,
    ) {
        val resources = appContext.withLocale(language.locale)
        val minute = 60_000L
        val hour = 60 * minute

        val alexId = personaDao.insert(
            PersonaEntity(
                displayName = "Alex Rivera",
                phoneNumber = "+1 (415) 555-0134",
                bio = resources.getString(R.string.seed_bio_developer),
                colorSeed = 5,
                createdAt = now,
            ),
        )
        val olenaId = personaDao.insert(
            PersonaEntity(
                displayName = "Olena Kovalenko",
                phoneNumber = "+380 67 555 0142",
                bio = resources.getString(R.string.seed_bio_designer),
                colorSeed = 0,
                createdAt = now,
            ),
        )
        val dmytroId = personaDao.insert(
            PersonaEntity(
                displayName = "Dmytro Shevchenko",
                phoneNumber = "+380 63 555 0178",
                bio = resources.getString(R.string.seed_bio_manager),
                colorSeed = 3,
                createdAt = now,
            ),
        )

        val designChatId = chatDao.insert(
            ChatEntity(
                title = resources.getString(R.string.seed_chat_design),
                type = ChatType.CHAT,
                about = resources.getString(R.string.seed_chat_design_about),
                colorSeed = 4,
                createdAt = now - 26 * hour,
                unreadCount = 2,
            ),
        )
        chatDao.insertMembers(
            listOf(ownerId, alexId, olenaId, dmytroId).map {
                ChatMemberEntity(designChatId, it, now)
            },
        )
        messageDao.insertAll(
            listOf(
                MessageEntity(
                    chatId = designChatId,
                    authorPersonaId = olenaId,
                    authorName = "Olena Kovalenko",
                    authorColorSeed = 0,
                    text = resources.getString(R.string.seed_msg_design_1),
                    timestamp = now - 25 * hour,
                    isOutgoing = false,
                ),
                MessageEntity(
                    chatId = designChatId,
                    authorPersonaId = ownerId,
                    authorName = ownerName,
                    authorColorSeed = ownerColorSeed,
                    text = resources.getString(R.string.seed_msg_design_2),
                    timestamp = now - 24 * hour,
                    isOutgoing = true,
                ),
                MessageEntity(
                    chatId = designChatId,
                    authorPersonaId = dmytroId,
                    authorName = "Dmytro Shevchenko",
                    authorColorSeed = 3,
                    text = resources.getString(R.string.seed_msg_design_3),
                    timestamp = now - 23 * hour,
                    isOutgoing = false,
                ),
                MessageEntity(
                    chatId = designChatId,
                    authorPersonaId = olenaId,
                    authorName = "Olena Kovalenko",
                    authorColorSeed = 0,
                    text = resources.getString(R.string.seed_msg_design_4),
                    timestamp = now - 2 * hour,
                    isOutgoing = false,
                ),
            ),
        )

        val channelId = chatDao.insert(
            ChatEntity(
                title = resources.getString(R.string.seed_channel_title),
                type = ChatType.CHANNEL,
                about = resources.getString(R.string.seed_channel_about),
                colorSeed = 6,
                createdAt = now - 50 * hour,
                isPinned = true,
                unreadCount = 1,
            ),
        )
        chatDao.insertMembers(
            listOf(ownerId, olenaId, alexId).map {
                ChatMemberEntity(channelId, it, now)
            },
        )
        messageDao.insertAll(
            listOf(
                MessageEntity(
                    chatId = channelId,
                    authorPersonaId = olenaId,
                    authorName = "Olena Kovalenko",
                    authorColorSeed = 0,
                    text = resources.getString(R.string.seed_msg_channel_1),
                    timestamp = now - 49 * hour,
                    isOutgoing = false,
                ),
                MessageEntity(
                    chatId = channelId,
                    authorPersonaId = alexId,
                    authorName = "Alex Rivera",
                    authorColorSeed = 5,
                    text = resources.getString(R.string.seed_msg_channel_2),
                    timestamp = now - 6 * hour,
                    isOutgoing = false,
                ),
            ),
        )

        val directChatId = chatDao.insert(
            ChatEntity(
                title = "Alex Rivera",
                type = ChatType.CHAT,
                about = resources.getString(R.string.seed_chat_alex_about),
                colorSeed = 5,
                createdAt = now - 4 * hour,
            ),
        )
        chatDao.insertMembers(
            listOf(ownerId, alexId).map {
                ChatMemberEntity(directChatId, it, now)
            },
        )
        messageDao.insertAll(
            listOf(
                MessageEntity(
                    chatId = directChatId,
                    authorPersonaId = alexId,
                    authorName = "Alex Rivera",
                    authorColorSeed = 5,
                    text = resources.getString(R.string.seed_msg_alex_1),
                    timestamp = now - 4 * hour,
                    isOutgoing = false,
                ),
                MessageEntity(
                    chatId = directChatId,
                    authorPersonaId = ownerId,
                    authorName = ownerName,
                    authorColorSeed = ownerColorSeed,
                    text = resources.getString(R.string.seed_msg_alex_2),
                    timestamp = now - 3 * hour,
                    isOutgoing = true,
                ),
            ),
        )
    }

    private fun usernameFrom(name: String): String {
        val base = name.lowercase().filter { it.isLetterOrDigit() || it == '_' }
        return base.ifBlank { "user" + Random.nextInt(1000, 10_000) }
    }
}
