package com.kelegram.messenger.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kelegram.messenger.data.local.AppDatabase
import com.kelegram.messenger.data.local.ChatType
import com.kelegram.messenger.data.repository.MessengerRepository
import com.kelegram.messenger.data.settings.AppLanguage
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
        repository = MessengerRepository(context, database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createProfileSeedsLocalSimulationContent() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)

        val profile = repository.profile.first()
        assertNotNull(profile)
        assertEquals("Jordan Lee", profile?.displayName)
        assertEquals("+380 67 123 45 67", profile?.phoneNumber)

        val chats = repository.chatSummaries.first()
        assertEquals(3, chats.size)
        assertTrue(chats.all { it.simulation })
        assertTrue(chats.any { it.type == ChatType.CHANNEL })
        assertTrue(chats.any { it.lastMessageText != null })

        val personas = repository.personas.first()
        assertTrue(personas.size >= 4)
        assertEquals(1, personas.count { it.isOwner })
    }

    @Test
    fun anyPersonaCanSendAMessage() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.UKRAINIAN)
        val chat = repository.chatSummaries.first().first { it.type == ChatType.CHAT }
        val sender = repository.members(chat.id).first().first { !it.isOwner }

        repository.sendMessage(chat.id, sender.id, "  Hello from a persona  ")

        val lastMessage = repository.messages(chat.id).first().last()
        assertEquals("Hello from a persona", lastMessage.text)
        assertEquals(sender.displayName, lastMessage.authorName)
        assertEquals(sender.colorSeed, lastMessage.authorColorSeed)
        assertFalse(lastMessage.isOutgoing)
        assertTrue(lastMessage.simulation)
    }

    @Test
    fun newChatContainsOwnerAndSelectedMembers() = runTest {
        repository.createProfile("Jordan Lee", "+1 (415) 555-0100", AppLanguage.RUSSIAN)
        val contact = repository.personas.first().first { !it.isOwner }

        val chatId = repository.createChat(
            title = "  Local channel  ",
            type = ChatType.CHANNEL,
            about = "Offline only",
            memberPersonaIds = listOf(contact.id),
        )

        val chat = repository.chat(chatId).first()
        assertNotNull(chat)
        assertEquals("Local channel", chat?.title)
        assertEquals(ChatType.CHANNEL, chat?.type)
        assertTrue(chat?.simulation == true)

        val members = repository.members(chatId).first()
        assertEquals(2, members.size)
        assertTrue(members.any { it.isOwner })
        assertTrue(members.any { it.id == contact.id })
    }

    @Test
    fun deletingPersonaKeepsHistoryAndOwnerIsProtected() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)
        val chat = repository.chatSummaries.first().first { it.type == ChatType.CHAT }
        val contact = repository.members(chat.id).first().first { !it.isOwner }
        val historyBefore = repository.messages(chat.id).first()

        repository.deletePersona(contact.id)

        assertTrue(repository.personas.first().none { it.id == contact.id })
        assertTrue(repository.members(chat.id).first().none { it.id == contact.id })
        val historyAfter = repository.messages(chat.id).first()
        assertEquals(historyBefore.size, historyAfter.size)
        assertTrue(historyAfter.all { it.authorName.isNotBlank() })

        val owner = repository.personas.first().first { it.isOwner }
        repository.deletePersona(owner.id)
        assertTrue(repository.personas.first().any { it.isOwner })
    }

    @Test
    fun clearingDataRemovesEverything() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)
        repository.clearAllData()

        assertNull(repository.profile.first())
        assertTrue(repository.chatSummaries.first().isEmpty())
        assertTrue(repository.personas.first().isEmpty())
        assertFalse(repository.hasProfile())
    }

    @Test
    fun profileUpdateKeepsOwnerPersonaInSync() = runTest {
        repository.createProfile("Jordan Lee", "+380 67 123 45 67", AppLanguage.ENGLISH)

        repository.updateProfile(
            displayName = "Jordan K. Lee",
            username = "jordan",
            bio = "Offline first",
            phoneNumber = "+380 67 000 11 22",
        )

        val profile = repository.profile.first()
        assertEquals("Jordan K. Lee", profile?.displayName)
        assertEquals("jordan", profile?.username)

        val owner = repository.personas.first().first { it.isOwner }
        assertEquals("Jordan K. Lee", owner.displayName)
        assertEquals("+380 67 000 11 22", owner.phoneNumber)
        assertEquals("Offline first", owner.bio)
    }
}
