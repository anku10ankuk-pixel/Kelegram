package com.kelegram.messenger.p2p

import android.content.Context
import com.kelegram.messenger.data.local.MessageEntity
import com.kelegram.messenger.data.local.MessageStatus
import com.kelegram.messenger.data.local.MessageType
import com.kelegram.messenger.data.repository.MessengerRepository
import com.kelegram.messenger.media.MediaStorage
import com.kelegram.messenger.media.StoredMedia
import com.kelegram.messenger.util.AvatarPalette
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Bridges the Nearby transport with the local database: turns connections into
 * chats, persists incoming messages and files, and reports transfer progress.
 */
class P2PCoordinator(
    context: Context,
    private val repository: MessengerRepository,
    private val mediaStorage: MediaStorage,
    private val scope: CoroutineScope,
) {

    private val manager = NearbyP2PManager(context)

    val state: StateFlow<P2PState> = manager.state

    private val _typing = MutableStateFlow<Map<String, Long>>(emptyMap())
    val typing: StateFlow<Map<String, Long>> = _typing.asStateFlow()

    private val _transfers = MutableStateFlow<Map<String, TransferProgress>>(emptyMap())
    val transfers: StateFlow<Map<String, TransferProgress>> = _transfers.asStateFlow()

    private val _online = MutableStateFlow<Set<String>>(emptySet())
    val online: StateFlow<Set<String>> = _online.asStateFlow()

    private val _lastTypingSent = mutableMapOf<Long, Long>()

    init {
        scope.launch {
            manager.events.collect { event -> handleEvent(event) }
        }
    }

    fun start(deviceName: String, profileName: String) {
        manager.start(deviceName, profileName)
    }

    fun stop() {
        manager.stop()
        _online.value = emptySet()
        _transfers.value = emptyMap()
    }

    fun connect(endpointId: String) {
        manager.connect(endpointId)
    }

    fun disconnect(endpointId: String) {
        manager.disconnect(endpointId)
    }

    fun isOnline(peerId: String?): Boolean = peerId != null && _online.value.contains(peerId)

    suspend fun sendText(chatId: Long, personaId: Long, text: String, replyTo: MessageEntity?) {
        val chat = repository.getChat(chatId) ?: return
        val peerId = chat.peerId ?: return
        val remoteId = UUID.randomUUID().toString()
        val messageId = repository.sendText(
            chatId = chatId,
            personaId = personaId,
            text = text,
            replyTo = replyTo,
            status = MessageStatus.SENDING,
            remoteId = remoteId,
        )
        val message = repository.lastMessage(chatId)
        manager.sendText(
            endpointId = peerId,
            id = remoteId,
            text = text,
            timestamp = message?.timestamp ?: System.currentTimeMillis(),
            replyTo = replyTo?.text,
        )
        if (messageId != 0L) repository.updateStatus(messageId, MessageStatus.SENT)
    }

    suspend fun sendAttachment(
        chatId: Long,
        personaId: Long,
        type: MessageType,
        media: StoredMedia,
        caption: String,
        durationMs: Long,
        waveform: String?,
        width: Int,
        height: Int,
        replyTo: MessageEntity?,
    ) {
        val chat = repository.getChat(chatId) ?: return
        val peerId = chat.peerId ?: return
        val remoteId = UUID.randomUUID().toString()
        repository.sendAttachment(
            chatId = chatId,
            personaId = personaId,
            type = type,
            media = media,
            caption = caption,
            durationMs = durationMs,
            waveform = waveform,
            width = width,
            height = height,
            replyTo = replyTo,
            status = MessageStatus.SENDING,
            remoteId = remoteId,
        )
        manager.sendFile(
            endpointId = peerId,
            meta = P2PProtocol.Envelope.FileMeta(
                id = remoteId,
                name = media.name,
                mime = media.mime,
                size = media.size,
                type = type,
                caption = caption,
                durationMs = durationMs,
                waveform = waveform,
                width = width,
                height = height,
            ),
            file = media.file,
        )
    }

    fun notifyTyping(chatId: Long) {
        val now = System.currentTimeMillis()
        val last = _lastTypingSent[chatId] ?: 0L
        if (now - last < 2_500) return
        _lastTypingSent[chatId] = now
        scope.launch {
            repository.getChat(chatId)?.peerId?.let { manager.sendTyping(it) }
        }
    }

    /** Called when a peer conversation is opened: every received message is read. */
    suspend fun markPeerMessagesRead(chatId: Long, messages: List<MessageEntity>) {
        val peerId = repository.getChat(chatId)?.peerId ?: return
        messages.filter { !it.isOutgoing }
            .mapNotNull { it.remoteId }
            .forEach { manager.sendAck(peerId, it, "READ") }
    }

    private fun handleEvent(event: P2PEvent) {
        when (event) {
            is P2PEvent.Connected -> {
                _online.update { it + event.endpointId }
                scope.launch {
                    val seed = (event.name.hashCode().let { code -> code and 0x7fffffff }) %
                        AvatarPalette.size
                    repository.ensurePeerChat(event.endpointId, event.name, seed)
                }
            }

            is P2PEvent.Disconnected -> _online.update { it - event.endpointId }

            is P2PEvent.TextReceived -> scope.launch {
                val chatId = peerChat(event.endpointId)
                repository.receivePeerMessage(
                    chatId = chatId,
                    peerName = repository.getChat(chatId)?.title ?: "Kelegram",
                    colorSeed = repository.getChat(chatId)?.colorSeed ?: 0,
                    type = MessageType.TEXT,
                    text = event.text,
                    media = null,
                    durationMs = 0,
                    waveform = null,
                    width = 0,
                    height = 0,
                    remoteId = event.id,
                    timestamp = event.timestamp,
                )
                manager.sendAck(event.endpointId, event.id, "DELIVERED")
            }

            is P2PEvent.FileReceived -> scope.launch {
                val chatId = peerChat(event.endpointId)
                val stored = mediaStorage.importFile(event.file, event.displayName, event.mime)
                repository.receivePeerMessage(
                    chatId = chatId,
                    peerName = repository.getChat(chatId)?.title ?: "Kelegram",
                    colorSeed = repository.getChat(chatId)?.colorSeed ?: 0,
                    type = com.kelegram.messenger.media.MediaTypes.typeFor(event.mime),
                    text = event.caption,
                    media = stored,
                    durationMs = event.durationMs,
                    waveform = event.waveform,
                    width = event.width,
                    height = event.height,
                    remoteId = event.id,
                )
                manager.sendAck(event.endpointId, event.id, "DELIVERED")
                _transfers.update { it - event.id }
            }

            is P2PEvent.Ack -> scope.launch {
                val status = if (event.status == "READ") {
                    MessageStatus.READ
                } else {
                    MessageStatus.DELIVERED
                }
                repository.updateStatusByRemoteId(event.id, status)
            }

            is P2PEvent.Typing -> _typing.update { it + (event.endpointId to System.currentTimeMillis()) }

            is P2PEvent.Progress -> _transfers.update {
                it + (event.progress.transferId to event.progress)
            }

            is P2PEvent.Failed -> Unit
        }
    }

    private suspend fun peerChat(endpointId: String): Long {
        val existing = repository.chatByPeer(endpointId)
        val chat = existing.firstOrNull()
        if (chat != null) return chat.id
        val peer = manager.state.value.peers.firstOrNull { it.endpointId == endpointId }
        val name = peer?.name ?: "Kelegram"
        val seed = (name.hashCode() and 0x7fffffff) % AvatarPalette.size
        return repository.ensurePeerChat(endpointId, name, seed)
    }
}
