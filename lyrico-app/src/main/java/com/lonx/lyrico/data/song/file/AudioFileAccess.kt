package com.lonx.lyrico.data.song.file

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.database.getLongOrNull
import androidx.core.database.getStringOrNull
import androidx.core.net.toUri
import com.lonx.lyrico.platform.storage.UriUtils
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class AudioFileInfo(
    val fileName: String,
    val filePath: String?,
    val fileSize: Long,
    val fileLastModified: Long,
    val durationMilliseconds: Int,
    val bitrate: Int,
    val sampleRate: Int,
    val channels: Int,
)

class AudioFileAccess(
    private val context: Context
) {
    /** 只在查看文件信息时查询文件属性，外部分享的 URI 不一定提供路径。 */
    internal suspend fun readFileInfo(uriString: String, known: AudioFileInfo): AudioFileInfo = withContext(Dispatchers.IO) {
        val uri = uriString.toUri()
        if (uri.scheme != "content") {
            val file = when (uri.scheme) {
                "file" -> uri.path?.let(::File)
                null, "" -> File(uriString)
                else -> null
            } ?: return@withContext known
            return@withContext known.copy(
                fileName = file.name,
                filePath = file.absolutePath,
                fileSize = file.length().takeIf { it > 0 } ?: known.fileSize,
                fileLastModified = file.lastModified().takeIf { it > 0 } ?: known.fileLastModified,
            )
        }
        val media = uri.authority == MediaStore.AUTHORITY
        val document = !media && DocumentsContract.isDocumentUri(context, uri)
        val columns = buildList {
            add(OpenableColumns.DISPLAY_NAME)
            add(OpenableColumns.SIZE)
            if (media) {
                add(MediaStore.MediaColumns.DATA)
                add(MediaStore.MediaColumns.DATE_MODIFIED)
            } else if (document) {
                add(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            }
        }
        queryFile(uri, columns.toTypedArray()) {
            val path = when {
                media -> text(MediaStore.MediaColumns.DATA) ?: known.filePath
                known.filePath != null -> known.filePath
                document && uri.authority == "com.android.externalstorage.documents" ->
                    UriUtils.externalStoragePath(context, DocumentsContract.getDocumentId(uri))
                else -> null
            }
            val modified = if (media) {
                number(MediaStore.MediaColumns.DATE_MODIFIED)?.times(1000L)
            } else {
                number(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            }
            known.copy(
                fileName = text(OpenableColumns.DISPLAY_NAME) ?: known.fileName,
                filePath = path,
                fileSize = number(OpenableColumns.SIZE)?.takeIf { it > 0 } ?: known.fileSize,
                fileLastModified = modified?.takeIf { it > 0 } ?: known.fileLastModified,
            )
        } ?: known
    }

    fun getDisplayName(uriString: String): String {
        val uri = uriString.toUri()
        return when (uri.scheme) {
            // 文档 URI 的末段可能只是 ID，不能用来匹配同名文件。
            "content" -> getOpenableDisplayName(uri)
            "file" -> uri.path?.let(::File)?.name
            else -> File(uriString).name
        }.orEmpty()
    }

    fun openReadableDescriptor(uriString: String, trace: (String) -> Unit = {}): ParcelFileDescriptor? {
        val uri = uriString.toUri()
        if (uri.scheme == "file" || uri.scheme.isNullOrBlank()) {
            val file = if (uri.scheme == "file") {
                File(uri.path ?: throw FileNotFoundException(uriString))
            } else {
                File(uriString)
            }
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        }

        return openContentDescriptor(uri, "r", trace)
    }

    fun openWritableDescriptor(uriString: String, trace: (String) -> Unit = {}): ParcelFileDescriptor? {
        val uri = uriString.toUri()
        if (uri.scheme == "file" || uri.scheme.isNullOrBlank()) {
            val file = if (uri.scheme == "file") {
                File(uri.path ?: throw FileNotFoundException(uriString))
            } else {
                File(uriString)
            }
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_WRITE)
        }

        return openContentDescriptor(uri, "rw", trace)
    }

    fun createWritePermissionIntentSender(uriString: String, trace: (String) -> Unit = {}): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null

        return try {
            val uri = uriString.toUri()
            val writableUri = uri.toWritableMediaStoreUri()
            trace("permissionMapping original=$uri mapped=$writableUri")
            if (writableUri == null) return null

            MediaStore.createWriteRequest(context.contentResolver, listOf(writableUri))
                .intentSender
        } catch (e: Exception) {
            trace("permissionRequest error=${e.stackTraceToString()}")
            Log.w(TAG, "Unable to create write permission request: $uriString", e)
            null
        }
    }

    fun writePermissionFromThrowable(uriString: String, throwable: Throwable, trace: (String) -> Unit = {}): IntentSender? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && throwable is RecoverableSecurityException) {
            trace("permissionRequest recoverableSecurityException uri=$uriString")
            return throwable.userAction.actionIntent.intentSender
        }
        if (throwable is SecurityException) {
            return createWritePermissionIntentSender(uriString, trace)
        }
        return null
    }

    fun deleteDocument(uri: Uri): Boolean {
        return DocumentsContract.deleteDocument(context.contentResolver, uri)
    }

    fun renameDocument(uri: Uri, newFileName: String): Uri? {
        return DocumentsContract.renameDocument(context.contentResolver, uri, newFileName)
    }

    fun isUriMissing(uri: Uri): Boolean {
        return try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { }
            false
        } catch (e: FileNotFoundException) {
            true
        } catch (e: SecurityException) {
            false
        } catch (e: Exception) {
            true
        }
    }

    fun openInputBytes(uri: Uri): ByteArray? {
        return context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }

    private fun openContentDescriptor(uri: Uri, mode: String, trace: (String) -> Unit = {}): ParcelFileDescriptor? {
        var originalFailure: Exception? = null
        var mappedFailure: Exception? = null
        fun attempt(target: Uri, mapped: Boolean = false): ParcelFileDescriptor? =
            tryOpenContentDescriptor(target, mode, trace) { error ->
                if (mapped) mappedFailure = error else originalFailure = error
            }
        val mediaStoreAudioUri = uri.toMediaStoreAudioUri()
        if (mediaStoreAudioUri != null && mediaStoreAudioUri != uri) {
            attempt(mediaStoreAudioUri, mapped = true)?.let { return it }
        }

        attempt(uri)?.let { return it }

        if (mediaStoreAudioUri == null && uri.scheme == "content") {
            findMediaStoreAudioUri(uri)?.let { matchedUri ->
                trace("descriptorMapping original=$uri matched=$matchedUri")
                attempt(matchedUri, mapped = true)?.let { return it }
            }
        }

        // Authorization applies to the mapped MediaStore item. Preserve its actual failure,
        // rather than turning every failed open (including missing files) into a permission request.
        if (mode == "rw") {
            // A provider-supplied recovery action is stronger evidence than a failed inferred mapping.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (originalFailure is RecoverableSecurityException) throw originalFailure!!
                if (mappedFailure is RecoverableSecurityException) throw mappedFailure!!
            }
            throw mappedFailure ?: originalFailure
                ?: FileNotFoundException("Provider returned no writable descriptor: $uri")
        }
        return null
    }

    private fun tryOpenContentDescriptor(
        uri: Uri,
        mode: String,
        trace: (String) -> Unit,
        onFailure: (Exception) -> Unit,
    ): ParcelFileDescriptor? {
        return try {
            context.contentResolver.openFileDescriptor(uri, mode).also {
                trace("openDescriptor uri=$uri mode=$mode result=${if (it == null) "null" else "opened"}")
                if (it == null) onFailure(FileNotFoundException("Provider returned no descriptor: $uri"))
            }
        } catch (e: SecurityException) {
            onFailure(e)
            trace("openDescriptor uri=$uri mode=$mode error=${e.stackTraceToString()}")
            null
        } catch (e: FileNotFoundException) {
            onFailure(e)
            trace("openDescriptor uri=$uri mode=$mode error=${e.stackTraceToString()}")
            null
        } catch (e: IllegalArgumentException) {
            onFailure(e)
            trace("openDescriptor uri=$uri mode=$mode error=${e.stackTraceToString()}")
            null
        }
    }

    private fun Uri.toWritableMediaStoreUri(): Uri? {
        return toMediaStoreAudioUri()
            ?: takeIf { scheme == "content" }?.let(::findMediaStoreAudioUri)
    }

    private fun findMediaStoreAudioUri(sourceUri: Uri): Uri? {
        sourceUri.toMediaStoreAudioUri()?.let { return it }
        if (sourceUri.scheme != "content") return null

        val displayName = getOpenableDisplayName(sourceUri)
            ?: sourceUri.lastPathSegment?.let(Uri::decode)
            ?: return null
        val sourceSize = queryFile(sourceUri, arrayOf(OpenableColumns.SIZE)) { number(OpenableColumns.SIZE) }
        val sourceRelativePath = inferRelativePath(sourceUri)
        // A name alone cannot identify an external file safely enough for editing.
        if (sourceSize == null && sourceRelativePath == null) return null

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.SIZE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = buildString {
            append("${MediaStore.Audio.Media.DISPLAY_NAME} = ?")
            if (sourceSize != null) {
                append(" AND ${MediaStore.Audio.Media.SIZE} = ?")
            }
        }
        val selectionArgs = buildList {
            add(displayName)
            sourceSize?.let { add(it.toString()) }
        }.toTypedArray()

        return try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val relativePathIndex = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    -1
                }

                var matchedUri: Uri? = null
                while (cursor.moveToNext()) {
                    val mediaUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        cursor.getLong(idIndex)
                    )
                    if (sourceRelativePath != null) {
                        if (relativePathIndex < 0 ||
                            cursor.getString(relativePathIndex)?.trimEnd('/') != sourceRelativePath.trimEnd('/')) {
                            continue
                        }
                    }
                    // Do not choose an arbitrary copy when multiple items match.
                    if (matchedUri != null) return@use null
                    matchedUri = mediaUri
                }
                matchedUri
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to match MediaStore audio uri: $sourceUri", e)
            null
        }
    }

    private fun Uri.toMediaStoreAudioUri(): Uri? {
        if (scheme != "content" || authority != "media") return null
        val id = runCatching { ContentUris.parseId(this) }.getOrNull()
            ?.takeIf { it >= 0L }
            ?: return null

        return when {
            isMediaStoreAudioItemUri(this) -> this
            isMediaStoreFilesItemUri(this) -> ContentUris.withAppendedId(
                MediaStore.Audio.Media.getContentUri(pathSegments.first()),
                id
            )
            else -> null
        }
    }

    private fun isMediaStoreAudioItemUri(uri: Uri): Boolean {
        if (!isMediaStoreItemUri(uri)) return false
        return uri.pathSegments.any { it == "audio" }
    }

    private fun isMediaStoreFilesItemUri(uri: Uri): Boolean {
        if (!isMediaStoreItemUri(uri)) return false
        return uri.pathSegments.any { it == "file" }
    }

    private fun isMediaStoreItemUri(uri: Uri): Boolean {
        if (uri.scheme != "content" || uri.authority != "media") return false
        return runCatching { ContentUris.parseId(uri) >= 0L }.getOrDefault(false)
    }

    private fun getOpenableDisplayName(uri: Uri): String? =
        queryFile(uri, arrayOf(OpenableColumns.DISPLAY_NAME)) { text(OpenableColumns.DISPLAY_NAME) }

    private inline fun <T> queryFile(uri: Uri, columns: Array<String>, read: Cursor.() -> T): T? {
        return try {
            context.contentResolver.query(uri, columns, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.read() else null
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            null
        }
    }

    private fun Cursor.text(column: String): String? =
        getColumnIndex(column).takeIf { it >= 0 }?.let(::getStringOrNull)?.takeIf { it.isNotBlank() }

    private fun Cursor.number(column: String): Long? =
        getColumnIndex(column).takeIf { it >= 0 }?.let(::getLongOrNull)

    private fun inferRelativePath(uri: Uri): String? {
        val documentRelativePath = inferDocumentRelativePath(uri)
        if (documentRelativePath != null) return documentRelativePath

        val pathSegments = uri.pathSegments
        val externalRootIndex = pathSegments.indexOfFirst {
            it == "external_files" || it == "external" || it == "external_storage"
        }
        if (externalRootIndex < 0 || pathSegments.size <= externalRootIndex + 2) return null

        return pathSegments
            .drop(externalRootIndex + 1)
            .dropLast(1)
            .joinToString("/")
            .takeIf { it.isNotBlank() }
            ?.let { "$it/" }
    }

    private fun inferDocumentRelativePath(uri: Uri): String? {
        return try {
            if (!DocumentsContract.isDocumentUri(context, uri)) return null

            val documentId = DocumentsContract.getDocumentId(uri)
            val relativePathWithFile = documentId.substringAfter(':', missingDelimiterValue = "")
            if (relativePathWithFile.isBlank()) return null

            relativePathWithFile.substringBeforeLast(
                delimiter = "/",
                missingDelimiterValue = ""
            ).takeIf { it.isNotBlank() }?.let { "$it/" }
        } catch (e: Exception) {
            null
        }
    }

    private companion object {
        const val TAG = "AudioFileAccess"
    }
}
