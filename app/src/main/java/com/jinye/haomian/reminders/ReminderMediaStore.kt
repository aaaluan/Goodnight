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

class ReminderMediaStore(context: Context) {
    private val appContext = context.applicationContext

    private fun mediaDir(): File = File(appContext.filesDir, "reminder_media").apply { mkdirs() }

    suspend fun import(type: ReminderType, kind: ReminderMediaKind, uri: Uri): ImportedMedia? =
        withContext(Dispatchers.IO) {
            val resolver = appContext.contentResolver
            val displayName = queryDisplayName(uri)
            val mime = runCatching { resolver.getType(uri) }.getOrNull()
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?: displayName?.substringAfterLast('.', "")?.takeIf { it.length in 1..8 && it.all(Char::isLetterOrDigit) }
                ?: ""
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
                null
            } else {
                ImportedMedia(
                    path = target.absolutePath,
                    name = displayName?.takeIf { it.isNotBlank() } ?: target.name,
                )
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
}
