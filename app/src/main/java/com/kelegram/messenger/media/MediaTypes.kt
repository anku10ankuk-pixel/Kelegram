package com.kelegram.messenger.media

import com.kelegram.messenger.data.local.MessageType

/** Maps MIME types onto the message payloads the UI knows how to render. */
object MediaTypes {

    fun typeFor(mime: String?): MessageType = when {
        mime == null -> MessageType.FILE
        mime.startsWith("image/") -> MessageType.PHOTO
        mime.startsWith("video/") -> MessageType.VIDEO
        mime.startsWith("audio/") -> MessageType.VOICE
        else -> MessageType.FILE
    }

    fun isImage(mime: String?): Boolean = mime?.startsWith("image/") == true

    fun isVideo(mime: String?): Boolean = mime?.startsWith("video/") == true

    fun formatSize(bytes: Long): String = when {
        bytes >= 1_000_000_000 -> String.format("%.1f GB", bytes / 1_000_000_000.0)
        bytes >= 1_000_000 -> String.format("%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000 -> String.format("%.1f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = (millis / 1000).coerceAtLeast(0)
        return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
    }
}
