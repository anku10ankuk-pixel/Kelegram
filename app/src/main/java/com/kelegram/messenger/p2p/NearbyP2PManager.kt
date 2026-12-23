package com.kelegram.messenger.p2p

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import java.io.File
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Thin wrapper around Google Nearby Connections that advertises this device,
 * discovers peers and exchanges control messages and files over Bluetooth and
 * Wi-Fi Direct. No internet connection is involved at any point.
 */
class NearbyP2PManager(context: Context) {

    private val client: ConnectionsClient = Nearby.getConnectionsClient(context.applicationContext)

    private val _state = MutableStateFlow(P2PState())
    val state: StateFlow<P2PState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<P2PEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<P2PEvent> = _events.asSharedFlow()

    private var localName: String = "Kelegram"
    private var profileName: String = ""
    private val endpointNames = mutableMapOf<String, String>()
    private val incomingFiles = mutableMapOf<Long, Payload>()
    private val pendingFiles = mutableMapOf<String, ArrayDeque<P2PProtocol.Envelope.FileMeta>>()
    private val outgoingPayloadIds = mutableMapOf<Long, String>()

    private val payloadCallback = object : PayloadCallback() {

        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            when (payload.type) {
                Payload.Type.BYTES -> {
                    val bytes = payload.asBytes() ?: return
                    handleEnvelope(endpointId, P2PProtocol.decode(bytes))
                }

                Payload.Type.FILE -> incomingFiles[payload.id] = payload
                else -> Unit
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            val percent = if (update.totalBytes > 0) {
                ((update.bytesTransferred * 100) / update.totalBytes).toInt().coerceIn(0, 100)
            } else {
                0
            }
            val transferId = outgoingPayloadIds[update.payloadId]
                ?: pendingFiles[endpointId]?.firstOrNull()?.id
                ?: update.payloadId.toString()

            if (update.status == PayloadTransferUpdate.Status.IN_PROGRESS) {
                _events.tryEmit(
                    P2PEvent.Progress(
                        TransferProgress(
                            endpointId = endpointId,
                            transferId = transferId,
                            percent = percent,
                            bytesTransferred = update.bytesTransferred,
                            totalBytes = update.totalBytes,
                        ),
                    ),
                )
            }

            if (update.status == PayloadTransferUpdate.Status.SUCCESS) {
                outgoingPayloadIds.remove(update.payloadId)
                val stored = incomingFiles.remove(update.payloadId)
                val file = stored?.asFile()?.asJavaFile()
                val meta = pendingFiles[endpointId]?.removeFirstOrNull()
                if (file != null && meta != null) {
                    _events.tryEmit(
                        P2PEvent.FileReceived(
                            endpointId = endpointId,
                            id = meta.id,
                            file = file,
                            displayName = meta.name,
                            mime = meta.mime,
                            caption = meta.caption,
                            durationMs = meta.durationMs,
                            waveform = meta.waveform,
                            width = meta.width,
                            height = meta.height,
                        ),
                    )
                }
            }
        }
    }

    private fun handleEnvelope(endpointId: String, envelope: P2PProtocol.Envelope?) {
        when (envelope) {
            is P2PProtocol.Envelope.Hello -> {
                endpointNames[endpointId] = envelope.name
                _events.tryEmit(P2PEvent.Connected(endpointId, envelope.name))
            }

            is P2PProtocol.Envelope.Text -> _events.tryEmit(
                P2PEvent.TextReceived(
                    endpointId = endpointId,
                    id = envelope.id,
                    text = envelope.text,
                    timestamp = envelope.timestamp,
                    replyTo = envelope.replyTo,
                ),
            )

            is P2PProtocol.Envelope.FileMeta -> {
                pendingFiles.getOrPut(endpointId) { ArrayDeque() }.addLast(envelope)
                _events.tryEmit(
                    P2PEvent.Progress(
                        TransferProgress(
                            endpointId = endpointId,
                            transferId = envelope.id,
                            percent = 0,
                            bytesTransferred = 0,
                            totalBytes = envelope.size,
                        ),
                    ),
                )
            }

            is P2PProtocol.Envelope.Ack -> _events.tryEmit(
                P2PEvent.Ack(endpointId, envelope.id, envelope.status),
            )

            P2PProtocol.Envelope.Typing -> _events.tryEmit(P2PEvent.Typing(endpointId))
            null -> Unit
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {

        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            client.acceptConnection(endpointId, payloadCallback)
            endpointNames[endpointId] = info.endpointName
            upsertPeer(endpointId, info.endpointName, PeerState.CONNECTING)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            val name = endpointNames[endpointId] ?: "Kelegram"
            if (result.status.isSuccess) {
                upsertPeer(endpointId, name, PeerState.CONNECTED)
                sendBytes(endpointId, P2PProtocol.hello(localName, profileName))
                _events.tryEmit(P2PEvent.Connected(endpointId, name))
            } else {
                upsertPeer(endpointId, name, PeerState.FAILED)
                _events.tryEmit(
                    P2PEvent.Failed(
                        endpointId,
                        result.status.statusMessage ?: "Connection failed",
                    ),
                )
            }
        }

        override fun onDisconnected(endpointId: String) {
            endpointNames.remove(endpointId)
            _state.update { current ->
                current.copy(peers = current.peers.filterNot { it.endpointId == endpointId })
            }
            _events.tryEmit(P2PEvent.Disconnected(endpointId))
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {

        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            upsertPeer(endpointId, info.endpointName, PeerState.DISCOVERED)
        }

        override fun onEndpointLost(endpointId: String) {
            _state.update { current ->
                current.copy(
                    peers = current.peers.filterNot {
                        it.endpointId == endpointId && it.state == PeerState.DISCOVERED
                    },
                )
            }
        }
    }

    /** Starts advertising this device and scanning for other Kelegram devices. */
    fun start(deviceName: String, profile: String) {
        localName = deviceName
        profileName = profile
        val strategy = Strategy.P2P_CLUSTER
        client.startAdvertising(
            deviceName,
            P2PProtocol.SERVICE_ID,
            connectionLifecycleCallback,
            AdvertisingOptions.Builder().setStrategy(strategy).build(),
        ).addOnSuccessListener {
            _state.update { it.copy(advertising = true, error = null) }
        }.addOnFailureListener { error ->
            _state.update { it.copy(advertising = false, error = error.message) }
        }

        client.startDiscovery(
            P2PProtocol.SERVICE_ID,
            endpointDiscoveryCallback,
            DiscoveryOptions.Builder().setStrategy(strategy).build(),
        ).addOnSuccessListener {
            _state.update { it.copy(discovering = true) }
        }.addOnFailureListener { error ->
            _state.update { it.copy(discovering = false, error = error.message) }
        }
    }

    fun stop() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        endpointNames.clear()
        pendingFiles.clear()
        incomingFiles.clear()
        outgoingPayloadIds.clear()
        _state.value = P2PState()
    }

    fun connect(endpointId: String) {
        upsertPeer(endpointId, endpointNames[endpointId] ?: "Kelegram", PeerState.CONNECTING)
        client.requestConnection(localName, endpointId, connectionLifecycleCallback)
            .addOnFailureListener { error ->
                upsertPeer(endpointId, endpointNames[endpointId] ?: "Kelegram", PeerState.FAILED)
                _events.tryEmit(P2PEvent.Failed(endpointId, error.message ?: "Connection failed"))
            }
    }

    fun disconnect(endpointId: String) {
        client.disconnectFromEndpoint(endpointId)
    }

    fun sendText(endpointId: String, id: String, text: String, timestamp: Long, replyTo: String?) {
        sendBytes(endpointId, P2PProtocol.text(id, text, timestamp, replyTo))
    }

    fun sendTyping(endpointId: String) {
        sendBytes(endpointId, P2PProtocol.typing())
    }

    fun sendAck(endpointId: String, id: String, status: String) {
        sendBytes(endpointId, P2PProtocol.ack(id, status))
    }

    fun sendFile(
        endpointId: String,
        meta: P2PProtocol.Envelope.FileMeta,
        file: File,
        onError: (String) -> Unit = {},
    ) {
        val metadataId = meta.id
        sendBytes(
            endpointId,
            P2PProtocol.fileMeta(
                id = meta.id,
                name = meta.name,
                mime = meta.mime,
                size = meta.size,
                type = meta.type,
                caption = meta.caption,
                durationMs = meta.durationMs,
                waveform = meta.waveform,
                width = meta.width,
                height = meta.height,
            ),
        )
        val payload = runCatching { Payload.fromFile(file) }.getOrNull()
        if (payload == null) {
            onError("File is no longer available")
            return
        }
        outgoingPayloadIds[payload.id] = metadataId
        client.sendPayload(endpointId, payload)
            .addOnFailureListener { error -> onError(error.message ?: "Transfer failed") }
    }

    private fun sendBytes(endpointId: String, bytes: ByteArray) {
        client.sendPayload(endpointId, Payload.fromBytes(bytes))
    }

    private fun upsertPeer(endpointId: String, name: String, state: PeerState) {
        _state.update { current ->
            val existing = current.peers.firstOrNull { it.endpointId == endpointId }
            val updated = if (existing == null) {
                current.peers + NearbyPeer(endpointId, name, state)
            } else {
                current.peers.map {
                    if (it.endpointId == endpointId) it.copy(name = name, state = state) else it
                }
            }
            current.copy(peers = updated.sortedWith(compareBy({ it.state.ordinal }, { it.name })))
        }
    }
}
