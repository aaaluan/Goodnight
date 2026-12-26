package com.jinye.haomian.reminders

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class ReminderMediaKind { AUDIO, VIDEO }

data class ImportedMedia(val path: String, val name: String)

sealed interface ReminderMediaImport {
    data class Success(val media: ImportedMedia) : ReminderMediaImport
    data object UnsupportedFormat : ReminderMediaImport
    data object Failed : ReminderMediaImport
}

class ReminderMediaStore(context: Context) {
    private val appContext = context.applicationContext

    private fun mediaDir(): File = File(appContext.filesDir, "reminder_media").apply { mkdirs() }

    suspend fun import(type: ReminderType, kind: ReminderMediaKind, uri: Uri): ReminderMediaImport =
        withContext(Dispatchers.IO) {
            val resolver = appContext.contentResolver
            val displayName = queryDisplayName(uri)
            val mime = runCatching { resolver.getType(uri) }.getOrNull()?.lowercase()
            val displayExt = displayName?.substringAfterLast('.', "")
                ?.lowercase()
                ?.takeIf { it.length in 1..8 && it.all(Char::isLetterOrDigit) }
            val mimeExt = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }?.lowercase()
            val ext = displayExt ?: mimeExt ?: ""
            if (!isSupported(kind, mime, displayExt ?: mimeExt)) {
                return@withContext ReminderMediaImport.UnsupportedFormat
            }
            val base = "${type.extraValue}_${kind.name.lowercase()}_${System.currentTimeMillis()}"
            val target = File(mediaDir(), if (ext.isEmpty()) base else "$base.$ext")
            val copied = runCatching {
                resolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                    true
                } ?: false
            }.getOrDefault(false)
            if (!copied || target.length() <= 0L) {
                target.delete()
                ReminderMediaImport.Failed
            } else {
                ReminderMediaImport.Success(
                    ImportedMedia(
                        path = target.absolutePath,
                        name = displayName?.takeIf { it.isNotBlank() } ?: target.name,
                    )
                )
            }
        }

    // Files shared by third-party apps are often typed as application/octet-stream, so the
    // extension counts as much as the MIME type.
    private fun isSupported(kind: ReminderMediaKind, mime: String?, ext: String?): Boolean {
        val m = mime.orEmpty()
        val e = ext.orEmpty()
        return when (kind) {
            ReminderMediaKind.AUDIO ->
                m.startsWith("audio/") || m == "application/ogg" || e in AUDIO_EXTENSIONS
            ReminderMediaKind.VIDEO ->
                m.startsWith("video/") || e in VIDEO_EXTENSIONS
        }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    fun deleteFile(path: String?) {
        if (path == null) return
        runCatching {
            val dir = mediaDir().canonicalFile
            val file = File(path).canonicalFile
            if (file.parentFile == dir) file.delete()
        }
    }

    fun deleteAll() {
        runCatching { mediaDir().listFiles()?.forEach { it.delete() } }
    }

    companion object {
        private val AUDIO_EXTENSIONS = setOf(
            "mp3", "wav", "m4a", "aac", "ogg", "oga", "opus", "flac", "amr", "awb", "mid", "midi", "mka",
        )
        private val VIDEO_EXTENSIONS = setOf(
            "mp4", "m4v", "3gp", "3g2", "mkv", "webm", "mov", "avi", "mpg", "mpeg", "ts", "m2ts", "flv",
        )
    }
}
