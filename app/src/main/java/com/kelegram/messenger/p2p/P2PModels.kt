package com.kelegram.messenger.p2p

import java.io.File

/** Connection state of a device that runs Kelegram nearby. */
enum class PeerState {
    DISCOVERED,
    CONNECTING,
    CONNECTED,
    FAILED,
}

data class NearbyPeer(
    val endpointId: String,
    val name: String,
    val state: PeerState = PeerState.DISCOVERED,
)

/** Everything the Nearby screen needs to render. */
data class P2PState(
    val discovering: Boolean = false,
    val advertising: Boolean = false,
    val peers: List<NearbyPeer> = emptyList(),
    val error: String? = null,
) {
    val isRunning: Boolean get() = discovering || advertising
}

/** Progress of an outgoing or incoming file transfer. */
data class TransferProgress(
    val endpointId: String,
    val transferId: String,
    val percent: Int,
    val bytesTransferred: Long,
    val totalBytes: Long,
)

sealed interface P2PEvent {
    data class Connected(val endpointId: String, val name: String) : P2PEvent

    data class Disconnected(val endpointId: String) : P2PEvent

    data class TextReceived(
        val endpointId: String,
        val id: String,
        val text: String,
        val timestamp: Long,
        val replyTo: String?,
    ) : P2PEvent

    data class FileReceived(
        val endpointId: String,
        val id: String,
        val file: File,
        val displayName: String,
        val mime: String,
        val caption: String,
        val durationMs: Long,
        val waveform: String?,
        val width: Int,
        val height: Int,
    ) : P2PEvent

    data class Ack(val endpointId: String, val id: String, val status: String) : P2PEvent

    data class Typing(val endpointId: String) : P2PEvent

    data class Progress(val progress: TransferProgress) : P2PEvent

    data class Failed(val endpointId: String, val reason: String) : P2PEvent
}
