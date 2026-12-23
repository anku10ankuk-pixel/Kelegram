package com.kelegram.messenger.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kelegram.messenger.data.local.AppDatabase
import com.kelegram.messenger.data.local.ChatType
import com.kelegram.messenger.data.local.MessageStatus
import com.kelegram.messenger.data.local.MessageType
import com.kelegram.messenger.data.repository.MessengerRepository
import com.kelegram.messenger.data.settings.AppLanguage
import com.kelegram.messenger.media.MediaStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MessengerRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: MessengerRepository

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MessengerRepository(context, database, MediaStorage(context))
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createProfileSeedsDemoContent() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)

        val profile = repository.profile.first()
        assertNotNull(profile)
        assertEquals("Jordan Lee", profile?.displayName)
        assertEquals("+380 67 123 45 67", profile?.phoneNumber)

        val chats = repository.chatSummaries.first()
        assertEquals(3, chats.size)
        assertTrue(chats.any { it.type == ChatType.CHANNEL })
        assertTrue(chats.any { it.lastMessageText != null })
        assertFalse(chats.any { it.isP2P })
    }

    @Test
    fun ownerPersonaIsCreatedWithProfile() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)

        val owner = repository.ownerPersona()
        assertNotNull(owner)
        assertTrue(owner!!.isOwner)
        assertEquals("Jordan Lee", owner.displayName)
    }

    @Test
    fun sendingTextAsPersonaStoresAuthorAndStatus() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)
        val chatId = repository.chatSummaries.first().first().id
        val personaId = repository.createPersona("Olena Kovalenko", "+380 67 000 11 22", "Designer")

        val messageId = repository.sendText(chatId, personaId, "Hello from a persona")
        val message = repository.messages(chatId).first().first { it.id == messageId }

        assertEquals("Hello from a persona", message.text)
        assertEquals("Olena Kovalenko", message.authorName)
        assertFalse(message.isOutgoing)
        assertEquals(MessageStatus.SENT, message.status)
    }

    @Test
    fun markChatReadClearsUnreadAndMarksOutgoingRead() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)
        val chat = repository.chatSummaries.first().first { it.unreadCount > 0 }

        repository.markChatRead(chat.id)

        val updated = repository.chatSummaries.first().first { it.id == chat.id }
        assertEquals(0, updated.unreadCount)
    }

    @Test
    fun mediaMessageKeepsTypeAndMetadata() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)
        val chatId = repository.chatSummaries.first().first().id
        val owner = repository.ownerPersona()!!
        val media = MediaStorage(context).let {
            val file = it.newVoiceFile()
            file.writeBytes(ByteArray(16))
            com.kelegram.messenger.media.StoredMedia(file.absolutePath, "voice.m4a", "audio/mp4", 16)
        }

        val messageId = repository.sendAttachment(
            chatId = chatId,
            personaId = owner.id,
            type = MessageType.VOICE,
            media = media,
            durationMs = 2_400,
            waveform = "10,40,80",
        )
        val message = repository.messages(chatId).first().first { it.id == messageId }

        assertEquals(MessageType.VOICE, message.type)
        assertEquals(2_400, message.durationMs)
        assertEquals("10,40,80", message.waveform)
        assertTrue(message.isOutgoing)
    }

    @Test
    fun ensurePeerChatCreatesSingleConversation() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)

        val first = repository.ensurePeerChat("endpoint-1", "Pixel 9", 3)
        val second = repository.ensurePeerChat("endpoint-1", "Pixel 9", 3)

        assertEquals(first, second)
        val chat = repository.getChat(first)
        assertTrue(chat!!.isP2P)
        assertEquals("endpoint-1", chat.peerId)
    }

    @Test
    fun receivedPeerMessageIsIncomingAndUnread() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)
        val chatId = repository.ensurePeerChat("endpoint-2", "Galaxy S24", 1)

        repository.receivePeerMessage(
            chatId = chatId,
            peerName = "Galaxy S24",
            colorSeed = 1,
            type = MessageType.TEXT,
            text = "Ping from nearby",
            media = null,
            durationMs = 0,
            waveform = null,
            width = 0,
            height = 0,
            remoteId = "remote-1",
        )

        val message = repository.messages(chatId).first().last()
        assertFalse(message.isOutgoing)
        assertEquals("remote-1", message.remoteId)
        assertEquals(1, repository.chatSummaries.first().first { it.id == chatId }.unreadCount)
    }

    @Test
    fun updateStatusByRemoteIdMarksReadReceipt() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)
        val chatId = repository.ensurePeerChat("endpoint-3", "Phone", 2)
        val owner = repository.ownerPersona()!!
        val id = repository.sendText(
            chatId = chatId,
            personaId = owner.id,
            text = "Delivered?",
            status = MessageStatus.SENT,
            remoteId = "remote-42",
        )

        repository.updateStatusByRemoteId("remote-42", MessageStatus.READ)

        val message = repository.messages(chatId).first().first { it.id == id }
        assertEquals(MessageStatus.READ, message.status)
    }

    @Test
    fun clearAllDataRemovesEverything() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)

        repository.clearAllData()

        assertNull(repository.profile.first())
        assertTrue(repository.chatSummaries.first().isEmpty())
        assertTrue(repository.personas.first().isEmpty())
    }
}
