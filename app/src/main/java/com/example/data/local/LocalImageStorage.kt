package com.example.data.local

import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object LocalImageStorage {
    private const val IMAGES_DIR_NAME = "holdon_images"
    private const val CAMERA_CACHE_DIR_NAME = "camera_captures"
    private const val TAG = "LocalImageStorage"

    private fun getImagesDir(context: Context): File {
        return File(context.applicationContext.filesDir, IMAGES_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    private fun getCameraCacheDir(context: Context): File {
        return File(context.applicationContext.cacheDir, CAMERA_CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    fun createCameraCaptureTarget(context: Context): Pair<File, Uri> {
        val dir = getCameraCacheDir(context)
        val file = File(dir, "capture_${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg")
        val authority = "${context.applicationContext.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context.applicationContext, authority, file)
        return file to uri
    }

    suspend fun copyUriToInternal(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                val mime = appCtx.contentResolver.getType(sourceUri)
                val ext = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
                    ?.lowercase()
                    ?.takeIf { it in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif") }
                    ?: "jpg"

                val targetFile = File(getImagesDir(appCtx), "img_${UUID.randomUUID()}.$ext")
                val inputStream = appCtx.contentResolver.openInputStream(sourceUri)
                    ?: error("無法開啟圖片來源：$sourceUri")

                inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val copied = input.copyTo(output)
                        if (copied <= 0L) {
                            targetFile.delete()
                            return@withContext null
                        }
                    }
                }
                targetFile.absolutePath
            }.onFailure { err ->
                Log.e(TAG, "Failed to copy image uri=$sourceUri", err)
            }.getOrNull()
        }

    suspend fun copyUrisToInternal(context: Context, sourceUris: List<Uri>): List<String> =
        withContext(Dispatchers.IO) {
            sourceUris.mapNotNull { copyUriToInternal(context, it) }
        }

    suspend fun moveFileToInternal(context: Context, sourceFile: File): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!sourceFile.exists() || sourceFile.length() <= 0L) return@withContext null
                val dest = File(getImagesDir(context), "img_${UUID.randomUUID()}.jpg")
                sourceFile.inputStream().use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                }
                sourceFile.delete()
                dest.absolutePath
            }.onFailure { err ->
                Log.e(TAG, "Failed to move camera capture file", err)
            }.getOrNull()
        }

    /**
     * Safely deletes image files only when located strictly inside the app's private holdon_images directory.
     */
    fun deleteInternalFiles(context: Context, paths: Collection<String>) {
        if (paths.isEmpty()) return
        val allowedRoot = runCatching { getImagesDir(context).canonicalPath }.getOrNull() ?: return
        paths.forEach { path ->
            runCatching {
                val file = File(path)
                val canonical = file.canonicalPath
                if (canonical.startsWith(allowedRoot) && file.exists()) {
                    file.delete()
                }
            }
        }
    }
}
