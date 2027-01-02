package com.lonx.lyrico.platform.storage

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import androidx.core.net.toUri

object UriUtils {
    private const val TAG = "UriUtils"

    fun getFileAbsolutePath(context: Context, treeUri: Uri): String? {
        return try {
            externalStoragePath(context, DocumentsContract.getTreeDocumentId(treeUri))
        } catch (e: Exception) {
            Log.w(TAG, "Unable to resolve storage tree", e)
            null
        }
    }

    /** 外部存储的目录与文件共用“卷名:相对路径”形式的文档 ID。 */
    internal fun externalStoragePath(context: Context, documentId: String): String? {
        val volume = documentId.substringBefore(':')
        val relativePath = documentId.substringAfter(':', "")
        val root = if (volume.equals("primary", ignoreCase = true)) {
            Environment.getExternalStorageDirectory().absolutePath
        } else {
            getExternalStoragePaths(context).firstOrNull { it.contains(volume) } ?: return null
        }
        return if (relativePath.isEmpty()) root else "$root/$relativePath"
    }

    fun hasPersistedReadPermission(context: Context, treeUriString: String?): Boolean {
        if (treeUriString.isNullOrBlank()) return false

        return try {
            val treeUri = treeUriString.toUri()
            context.contentResolver.persistedUriPermissions.any { permission ->
                permission.isReadPermission && permission.uri == treeUri
            }
        } catch (e: Exception) {
            false
        }
    }

    fun releasePersistedPermission(contentResolver: ContentResolver, treeUriString: String?): Boolean {
        if (treeUriString.isNullOrBlank()) return true

        val treeUri = try {
            treeUriString.toUri()
        } catch (e: Exception) {
            Log.w(TAG, "Invalid tree uri: $treeUriString", e)
            return true
        }

        val matchingPermissions = contentResolver.persistedUriPermissions
            .filter { permission -> isSameTreeUri(permission.uri, treeUri) }

        matchingPermissions.forEach { permission ->
            if (permission.isReadPermission) {
                releasePersistedPermissionFlag(
                    contentResolver = contentResolver,
                    uri = permission.uri,
                    flag = Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            if (permission.isWritePermission) {
                releasePersistedPermissionFlag(
                    contentResolver = contentResolver,
                    uri = permission.uri,
                    flag = Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }

        return contentResolver.persistedUriPermissions.none { permission ->
            isSameTreeUri(permission.uri, treeUri)
        }
    }

    private fun releasePersistedPermissionFlag(
        contentResolver: ContentResolver,
        uri: Uri,
        flag: Int
    ) {
        try {
            contentResolver.releasePersistableUriPermission(uri, flag)
        } catch (e: SecurityException) {
            Log.w(TAG, "Failed to release persisted permission: uri=$uri flag=$flag", e)
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected error releasing persisted permission: uri=$uri flag=$flag", e)
        }
    }

    private fun isSameTreeUri(left: Uri, right: Uri): Boolean {
        if (left == right) return true

        return try {
            DocumentsContract.isTreeUri(left) &&
                    DocumentsContract.isTreeUri(right) &&
                    left.authority == right.authority &&
                    DocumentsContract.getTreeDocumentId(left) == DocumentsContract.getTreeDocumentId(right)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 从 MediaStore URI（content://media/...）取文件名。
     */
    fun getMediaStoreFileName(contentResolver: ContentResolver, mediaUri: Uri): String? {
        return try {
            val projection = arrayOf(MediaStore.Audio.Media.DISPLAY_NAME)
            contentResolver.query(
                mediaUri,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val displayNameIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                    cursor.getString(displayNameIndex)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 获取所有可能的外部存储路径（包括 SD 卡）
     */
    private fun getExternalStoragePaths(context: Context): List<String> {
        val paths = mutableListOf<String>()
        val externalFilesDirs = context.getExternalFilesDirs(null)
        for (file in externalFilesDirs) {
            if (file != null) {
                val path = file.absolutePath
                if (path.contains("/Android/data")) {
                    paths.add(path.substringBefore("/Android/data"))
                }
            }
        }
        return paths
    }
}
