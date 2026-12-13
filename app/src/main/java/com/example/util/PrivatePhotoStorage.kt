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

    /**
     * Pure string-to-File parser with ZERO disk I/O — safe to call during Compose composition.
     * Coil validates and decodes the file asynchronously on its I/O dispatcher.
     */
    fun parsePrivateFileOrNull(photoRef: String?): File? {
        if (photoRef.isNullOrBlank()) return null
        val path = when {
            photoRef.startsWith("file://") -> {
                runCatching { java.net.URI(photoRef).path }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: photoRef.removePrefix("file://").takeIf { it.startsWith("/") }
            }
            photoRef.startsWith("/") -> photoRef
            else -> null
        } ?: return null
        return File(path)
    }

    /**
     * Verifies existence on disk — call only from background I/O or tests, never from UI composition.
     */
    fun resolvePrivateFileOrNull(photoRef: String?): File? {
        val file = parsePrivateFileOrNull(photoRef) ?: return null
        return if (file.exists() && file.length() > 0L) file else null
    }
}
