package com.kelegram.messenger.ui.screens.chat

import android.net.Uri
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kelegram.messenger.core.ServiceLocator
import com.kelegram.messenger.data.local.ChatEntity
import com.kelegram.messenger.data.local.MessageEntity
import com.kelegram.messenger.data.local.MessageStatus
import com.kelegram.messenger.data.local.MessageType
import com.kelegram.messenger.data.local.PersonaEntity
import com.kelegram.messenger.media.MediaTypes
import com.kelegram.messenger.p2p.TransferProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val chat: ChatEntity? = null,
    val messages: List<MessageEntity> = emptyList(),
    val members: List<PersonaEntity> = emptyList(),
    val sender: PersonaEntity? = null,
    val draft: TextFieldValue = TextFieldValue(),
    val replyTo: MessageEntity? = null,
    val recording: Boolean = false,
    val recordingMillis: Long = 0L,
    val amplitudes: List<Int> = emptyList(),
    val transfers: Map<String, TransferProgress> = emptyMap(),
    val peerTypingAt: Long? = null,
    val online: Boolean = false,
    val loading: Boolean = true,
)

/**
 * Drives a conversation: persona switching, replies, voice recording and the
 * exchange of media with nearby peers.
 */
class ChatViewModel(private val chatId: Long) : ViewModel() {

    private val repository = ServiceLocator.repository
    private val p2p = ServiceLocator.p2p
    private val mediaStorage = ServiceLocator.mediaStorage
    private val recorder = ServiceLocator.voiceRecorder

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    private val selectedSenderId = MutableStateFlow<Long?>(null)
    private var recordingTicker: Job? = null
    private var readMarked = false

    init {
        viewModelScope.launch {
            repository.chat(chatId).collect { chat ->
                _state.update { it.copy(chat = chat, loading = false) }
            }
        }
        viewModelScope.launch {
            repository.members(chatId).collect { members ->
                val sender = members.firstOrNull { it.id == selectedSenderId.value }
                    ?: members.firstOrNull { it.isOwner }
                    ?: members.firstOrNull()
                _state.update { it.copy(members = members, sender = sender) }
            }
        }
        viewModelScope.launch {
            repository.messages(chatId).collect { messages ->
                _state.update { it.copy(messages = messages) }
                if (!readMarked) {
                    readMarked = true
                    repository.markChatRead(chatId)
                    p2p.markPeerMessagesRead(chatId, messages)
                }
            }
        }
        viewModelScope.launch {
            recorder.amplitudes.collect { levels ->
                _state.update { it.copy(amplitudes = levels) }
            }
        }
        viewModelScope.launch {
            recorder.recording.collect { active ->
                _state.update { it.copy(recording = active) }
            }
        }
        viewModelScope.launch {
            p2p.transfers.collect { transfers ->
                _state.update { it.copy(transfers = transfers) }
            }
        }
        viewModelScope.launch {
            p2p.typing.collect { typing ->
                val peerId = _state.value.chat?.peerId
                _state.update { it.copy(peerTypingAt = peerId?.let { id -> typing[id] }) }
            }
        }
        viewModelScope.launch {
            p2p.online.collect { online ->
                val peerId = _state.value.chat?.peerId
                _state.update { it.copy(online = peerId != null && online.contains(peerId)) }
            }
        }
    }

    fun onDraftChange(value: TextFieldValue) {
        _state.update { it.copy(draft = value) }
        p2p.notifyTyping(chatId)
    }

    fun selectSender(personaId: Long) {
        selectedSenderId.value = personaId
        val sender = _state.value.members.firstOrNull { it.id == personaId }
        _state.update { it.copy(sender = sender) }
    }

    fun setReply(message: MessageEntity) {
        _state.update { it.copy(replyTo = message) }
    }

    fun cancelReply() {
        _state.update { it.copy(replyTo = null) }
    }

    fun send() {
        val current = _state.value
        val sender = current.sender ?: return
        val text = current.draft.text.trim()
        if (text.isEmpty()) return
        val reply = current.replyTo
        _state.update { it.copy(draft = TextFieldValue(), replyTo = null) }
        viewModelScope.launch {
            if (current.chat?.isP2P == true) {
                p2p.sendText(chatId, sender.id, text, reply)
            } else {
                repository.sendText(chatId, sender.id, text, reply)
            }
        }
    }

    fun startRecording() {
        if (_state.value.recording) return
        val started = recorder.start(mediaStorage.newVoiceFile())
        if (!started) return
        recordingTicker?.cancel()
        recordingTicker = viewModelScope.launch {
            val start = System.currentTimeMillis()
            while (true) {
                _state.update { it.copy(recordingMillis = System.currentTimeMillis() - start) }
                delay(100)
            }
        }
    }

    fun stopRecording() {
        recordingTicker?.cancel()
        val recorded = recorder.stop() ?: return
        _state.update { it.copy(recordingMillis = 0L) }
        if (recorded.durationMs < 600) {
            recorded.file.delete()
            return
        }
        val sender = _state.value.sender ?: return
        viewModelScope.launch {
            val stored = mediaStorage.importFile(recorded.file, "voice.m4a", "audio/mp4")
            sendMedia(MessageType.VOICE, stored.path, stored.name, stored.mime, stored.size, recorded.durationMs, recorded.waveform)
        }
    }

    fun cancelRecording() {
        recordingTicker?.cancel()
        recorder.cancel()
        _state.update { it.copy(recordingMillis = 0L) }
    }

    fun sendPickedMedia(uri: Uri) {
        val sender = _state.value.sender ?: return
        viewModelScope.launch {
            val stored = runCatching { mediaStorage.import(uri) }.getOrNull() ?: return@launch
            val type = MediaTypes.typeFor(stored.mime)
            val (width, height) = if (type == MessageType.PHOTO || type == MessageType.VIDEO) {
                imageSize(stored.path)
            } else {
                0 to 0
            }
            sendMedia(type, stored.path, stored.name, stored.mime, stored.size, 0, null, width, height)
        }
    }

    fun sendRoundel(path: String, durationMs: Long) {
        viewModelScope.launch {
            val file = java.io.File(path)
            val stored = mediaStorage.importFile(file, file.name, "video/mp4")
            sendMedia(MessageType.ROUNDEL, stored.path, stored.name, stored.mime, stored.size, durationMs, null)
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory(chatId) }
    }

    fun deleteChat() {
        viewModelScope.launch {
            repository.deleteChat(chatId)
            _deleted.value = true
        }
    }

    private suspend fun sendMedia(
        type: MessageType,
        path: String,
        name: String,
        mime: String,
        size: Long,
        durationMs: Long,
        waveform: String?,
        width: Int = 0,
        height: Int = 0,
    ) {
        val current = _state.value
        val sender = current.sender ?: return
        val reply = current.replyTo
        _state.update { it.copy(replyTo = null) }
        val stored = com.kelegram.messenger.media.StoredMedia(path, name, mime, size)
        if (current.chat?.isP2P == true) {
            p2p.sendAttachment(
                chatId = chatId,
                personaId = sender.id,
                type = type,
                media = stored,
                caption = "",
                durationMs = durationMs,
                waveform = waveform,
                width = width,
                height = height,
                replyTo = reply,
            )
        } else {
            repository.sendAttachment(
                chatId = chatId,
                personaId = sender.id,
                type = type,
                media = stored,
                durationMs = durationMs,
                waveform = waveform,
                width = width,
                height = height,
                replyTo = reply,
                status = MessageStatus.SENT,
            )
        }
    }

    private fun imageSize(path: String): Pair<Int, Int> = runCatching {
        val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(path, options)
        options.outWidth to options.outHeight
    }.getOrDefault(0 to 0)

    companion object {
        fun factory(chatId: Long) = viewModelFactory {
            initializer { ChatViewModel(chatId) }
        }
    }
}
