package com.example.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Persists user-selected client photos into app-private internal storage (filesDir)
 * so private photos remain readable permanently after app restart without requiring
 * any broad external storage permissions.
 */
object PrivatePhotoStorage {
    private const val PHOTOS_DIR = "private_visit_photos"

    suspend fun persistPickedPhoto(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val dir = File(appContext.filesDir, PHOTOS_DIR).apply {
                    if (!exists()) mkdirs()
                }
                val destFile = File(dir, "visit_${UUID.randomUUID()}.jpg")
                appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                } ?: return@runCatching null

                if (destFile.exists() && destFile.length() > 0L) {
                    destFile.absolutePath
                } else {
                    destFile.delete()
                    null
                }
            }.getOrNull()
        }

    fun isPrivateStoredPath(photoRef: String?): Boolean {
        if (photoRef.isNullOrBlank()) return false
        return photoRef.startsWith("/") || photoRef.startsWith("file://")
    }

    fun resolvePrivateFileOrNull(photoRef: String?): File? {
        if (photoRef.isNullOrBlank()) return null
        val path = when {
            photoRef.startsWith("file://") -> Uri.parse(photoRef).path
            photoRef.startsWith("/") -> photoRef
            else -> null
        } ?: return null
        val file = File(path)
        return if (file.exists() && file.length() > 0L) file else null
    }
}
