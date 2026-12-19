package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object MediaStorageHelper {
    private const val MEDIA_DIR = "gamfer_media"

    suspend fun copyPickedImageToAppStorage(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, MEDIA_DIR)
                if (!dir.exists()) dir.mkdirs()
                val dest = File(dir, "img_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null
                if (dest.length() > 0L) dest.absolutePath else {
                    dest.delete()
                    null
                }
            }.getOrNull()
        }

    suspend fun copyPickedImagesToAppStorage(context: Context, uris: List<Uri>): List<String> =
        uris.mapNotNull { copyPickedImageToAppStorage(context, it) }

    fun deleteMediaFile(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == MEDIA_DIR) {
                file.delete()
            }
        }
    }

    fun deleteMediaFiles(paths: List<String>) {
        paths.forEach { deleteMediaFile(it) }
    }
}
