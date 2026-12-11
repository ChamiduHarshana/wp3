package com.example.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class StatusMediaItem(
    val uri: Uri,
    val name: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val lastModified: Long
)

object StatusSafHelper {

    fun buildInitialStatusTreeUri(isBusiness: Boolean = false): Uri {
        val docId = if (isBusiness) {
            "primary:Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"
        } else {
            "primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses"
        }
        return DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            docId
        )
    }

    suspend fun scanStatusFolder(context: Context, treeUri: Uri): List<StatusMediaItem> =
        withContext(Dispatchers.IO) {
            val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
            if (!root.exists() || !root.canRead()) return@withContext emptyList()

            val imageExt = setOf("jpg", "jpeg", "png", "webp")
            val videoExt = setOf("mp4", "mkv", "3gp")

            root.listFiles()
                .asSequence()
                .filter { it.isFile }
                .mapNotNull { file ->
                    val fileName = file.name ?: return@mapNotNull null
                    if (fileName.startsWith(".")) return@mapNotNull null
                    val ext = fileName.substringAfterLast('.', "").lowercase()
                    val isVideo = when {
                        ext in videoExt -> true
                        ext in imageExt -> false
                        else -> return@mapNotNull null
                    }
                    StatusMediaItem(
                        uri = file.uri,
                        name = fileName,
                        isVideo = isVideo,
                        sizeBytes = file.length(),
                        lastModified = file.lastModified()
                    )
                }
                .sortedByDescending { it.lastModified }
                .toList()
        }

    suspend fun saveStatusToGallery(context: Context, item: StatusMediaItem): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mimeType = if (item.isVideo) "video/mp4" else {
                    if (item.name.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"
                }
                val targetCollection = if (item.isVideo) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else {
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    }
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else {
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    }
                }

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "WAToolkit_${System.currentTimeMillis()}_${item.name}")
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val relPath = if (item.isVideo) {
                            "${Environment.DIRECTORY_MOVIES}/WA Toolkit"
                        } else {
                            "${Environment.DIRECTORY_PICTURES}/WA Toolkit"
                        }
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }

                val destUri = resolver.insert(targetCollection, values) ?: return@withContext false
                resolver.openInputStream(item.uri)?.use { input ->
                    resolver.openOutputStream(destUri)?.use { output ->
                        input.copyTo(output)
                    } ?: return@withContext false
                } ?: return@withContext false

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val publishValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(destUri, publishValues, null, null)
                }
                true
            } catch (_: Exception) {
                false
            }
        }
}
