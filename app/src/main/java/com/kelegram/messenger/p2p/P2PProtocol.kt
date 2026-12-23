package com.kelegram.messenger.p2p

import com.kelegram.messenger.data.local.MessageType
import org.json.JSONObject

/** Wire format exchanged between two Kelegram devices over Nearby Connections. */
object P2PProtocol {

    const val SERVICE_ID = "com.kelegram.messenger.p2p"
    private const val VERSION = 1

    sealed interface Envelope {
        data class Hello(val name: String, val profileName: String) : Envelope

        data class Text(
            val id: String,
            val text: String,
            val timestamp: Long,
            val replyTo: String?,
        ) : Envelope

        data class FileMeta(
            val id: String,
            val name: String,
            val mime: String,
            val size: Long,
            val type: MessageType,
            val caption: String,
            val durationMs: Long,
            val waveform: String?,
            val width: Int,
            val height: Int,
        ) : Envelope

        data class Ack(val id: String, val status: String) : Envelope

        data object Typing : Envelope
    }

    fun hello(name: String, profileName: String): ByteArray =
        JSONObject()
            .put("v", VERSION)
            .put("kind", "hello")
            .put("name", name)
            .put("profile", profileName)
            .toString()
            .toByteArray()

    fun text(id: String, text: String, timestamp: Long, replyTo: String?): ByteArray =
        JSONObject()
            .put("v", VERSION)
            .put("kind", "text")
            .put("id", id)
            .put("text", text)
            .put("ts", timestamp)
            .put("reply", replyTo)
            .toString()
            .toByteArray()

    fun fileMeta(
        id: String,
        name: String,
        mime: String,
        size: Long,
        type: MessageType,
        caption: String,
        durationMs: Long,
        waveform: String?,
        width: Int,
        height: Int,
    ): ByteArray =
        JSONObject()
            .put("v", VERSION)
            .put("kind", "file")
            .put("id", id)
            .put("name", name)
            .put("mime", mime)
            .put("size", size)
            .put("type", type.name)
            .put("caption", caption)
            .put("duration", durationMs)
            .put("waveform", waveform)
            .put("width", width)
            .put("height", height)
            .toString()
            .toByteArray()

    fun ack(id: String, status: String): ByteArray =
        JSONObject()
            .put("v", VERSION)
            .put("kind", "ack")
            .put("id", id)
            .put("status", status)
            .toString()
            .toByteArray()

    fun typing(): ByteArray =
        JSONObject().put("v", VERSION).put("kind", "typing").toString().toByteArray()

    fun decode(bytes: ByteArray): Envelope? = runCatching {
        val json = JSONObject(String(bytes, Charsets.UTF_8))
        when (json.optString("kind")) {
            "hello" -> Envelope.Hello(
                name = json.optString("name"),
                profileName = json.optString("profile"),
            )

            "text" -> Envelope.Text(
                id = json.getString("id"),
                text = json.optString("text"),
                timestamp = json.optLong("ts", System.currentTimeMillis()),
                replyTo = json.optString("reply").takeIf { it.isNotBlank() && it != "null" },
            )

            "file" -> Envelope.FileMeta(
                id = json.getString("id"),
                name = json.optString("name"),
                mime = json.optString("mime", "application/octet-stream"),
                size = json.optLong("size"),
                type = MessageType.entries.firstOrNull { it.name == json.optString("type") }
                    ?: MessageType.FILE,
                caption = json.optString("caption"),
                durationMs = json.optLong("duration"),
                waveform = json.optString("waveform").takeIf { it.isNotBlank() && it != "null" },
                width = json.optInt("width"),
                height = json.optInt("height"),
            )

            "ack" -> Envelope.Ack(
                id = json.getString("id"),
                status = json.optString("status", "DELIVERED"),
            )
            "typing" -> Envelope.Typing
            else -> null
        }
    }.getOrNull()
}
