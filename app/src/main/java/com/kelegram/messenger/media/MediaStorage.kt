package com.kelegram.messenger.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A file copied into the app private storage, ready to be shown or sent. */
data class StoredMedia(
    val path: String,
    val name: String,
    val mime: String,
    val size: Long,
) {
    val file: File get() = File(path)
}

/**
 * Copies picked or received content into the app sandbox so messages keep
 * working after the source document is gone and so nearby devices can read it.
 */
class MediaStorage(private val context: Context) {

    private val mediaDir: File
        get() = File(context.filesDir, "media").apply { mkdirs() }

    private val voiceDir: File
        get() = File(context.filesDir, "voice").apply { mkdirs() }

    private val roundelDir: File
        get() = File(context.filesDir, "roundels").apply { mkdirs() }

    suspend fun import(uri: Uri): StoredMedia = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: guessMime(uri.toString())
        var name = queryName(uri) ?: "file_${System.currentTimeMillis()}"
        if (!name.contains('.')) name = "$name.${extensionFor(mime)}"
        val target = File(mediaDir, "${UUID.randomUUID()}_${name.sanitizeFileName()}")
        resolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        StoredMedia(
            path = target.absolutePath,
            name = name,
            mime = mime,
            size = target.length(),
        )
    }

    suspend fun importFile(file: File, name: String, mime: String): StoredMedia =
        withContext(Dispatchers.IO) {
            val target = File(mediaDir, "${UUID.randomUUID()}_${name.sanitizeFileName()}")
            file.copyTo(target, overwrite = true)
            StoredMedia(target.absolutePath, name, mime, target.length())
        }

    fun newVoiceFile(): File = File(voiceDir, "voice_${System.currentTimeMillis()}.m4a")

    fun newRoundelFile(): File = File(roundelDir, "roundel_${System.currentTimeMillis()}.mp4")

    fun delete(path: String?) {
        path?.let { runCatching { File(it).delete() } }
    }

    private fun queryName(uri: Uri): String? =
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
        }.getOrNull()

    private fun guessMime(path: String): String {
        val ext = path.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"
    }

    private fun extensionFor(mime: String): String =
        MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"

    private fun String.sanitizeFileName(): String =
        replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "file" }
}
