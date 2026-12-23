package com.lonx.lyrico.data.song.tag

import android.content.Context
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.net.toUri
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.type
import com.lonx.audiotag.rw.AudioTagReader
import com.lonx.audiotag.rw.AudioTagWriter
import com.lonx.lyrico.data.cache.CacheCategory
import com.lonx.lyrico.data.cache.CacheDirectories
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.log.newLogOperation
import com.lonx.lyrico.data.log.recordOperation
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.file.AudioFileAccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class AudioTagRepositoryImpl(
    private val context: Context,
    private val fileAccess: AudioFileAccess,
    private val pictureResolver: PictureMutationResolver,
    private val settingsRepository: SettingsRepository,
    private val appLogRepository: AppLogRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AudioTagRepository {

    override suspend fun read(
        uri: String,
        options: AudioTagReadOptions
    ): AudioTagData = withContext(ioDispatcher) {
        val displayName = options.fileName ?: fileAccess.getDisplayName(uri)
        try {
            readFromUri(
                uri = uri,
                displayName = displayName,
                strict = options.strict,
                readPictures = options.readPictures,
                separator = options.multiValueSeparator ?: settingsRepository.separator.first()
            )
        } catch (error: Exception) {
            if (error is CancellationException || options.strict) throw error
            Log.e(TAG, "Failed to read audio tags: $uri", error)
            AudioTagData(fileName = displayName)
        } catch (error: LinkageError) {
            appLogRepository.recordOperation(
                AppLogType.METADATA, TAG, "Audio tag library failed",
                "uri=$uri\nname=$displayName\n${error.stackTraceToString()}", uri, AppLogLevel.ERROR
            )
            if (options.strict) throw IllegalStateException("Audio tag library failed", error)
            AudioTagData(fileName = displayName)
        }
    }

    override suspend fun write(
        uri: String,
        mutation: AudioTagMutation,
        readBackPictures: Boolean
    ): AudioTagWriteResult = withContext(ioDispatcher + newLogOperation("tag-write")) {
        val started = System.nanoTime()
        var stage = "resolve-pictures"
        val accessTrace = mutableListOf<String>()
        val trace: (String) -> Unit = { if (accessTrace.size < 16) accessTrace += it }
        val details = "uri=$uri\ntagKeys=${mutation.updates.keys}\nratingChanged=${mutation.rating != null}" +
            "\npicturesChanged=${mutation.pictureUpdate != PictureUpdate.Unchanged}"
        appLogRepository.recordOperation(AppLogType.METADATA, TAG, "Tag write started", details, uri)
        val result = try {
            val pictures = pictureResolver.resolve(mutation.pictureUpdate) {
                read(uri, AudioTagReadOptions(strict = true))
            }
            if (!mutation.isEmpty()) {
                stage = "open-writable-descriptor"
                val writable = fileAccess.openWritableDescriptor(uri, trace)
                    ?: throw IllegalStateException("Unable to open writable descriptor")
                writable.use { descriptor ->
                    stage = "write-tags"
                    val saved = AudioTagWriter.write(
                        pfd = descriptor,
                        updates = mutation.updates,
                        rating = mutation.rating,
                        pictures = pictures
                    )
                    check(saved) { "Audio tag write failed" }
                }
            }

            stage = "read-back"
            val saved = read(uri, AudioTagReadOptions(strict = true, readPictures = readBackPictures || pictures != null))
            val mismatch = mutation.firstMismatch(saved, pictures)
            if (mismatch == null) {
                AudioTagWriteResult.Success(saved)
            } else {
                AudioTagWriteResult.Failed(IllegalStateException("Tag verification failed: $mismatch"), saved)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            trace("originalError=${e.stackTraceToString()}")
            val permission = if (stage == "open-writable-descriptor" || stage == "write-tags") {
                fileAccess.writePermissionFromThrowable(uri, e, trace)
            } else null
            if (permission != null) AudioTagWriteResult.PermissionRequired(permission) else AudioTagWriteResult.Failed(e)
        } catch (error: LinkageError) {
            AudioTagWriteResult.Failed(error)
        }
        val outcome = when (result) {
            is AudioTagWriteResult.Success -> "success"
            is AudioTagWriteResult.PermissionRequired -> "permission-required"
            is AudioTagWriteResult.Failed -> "failed"
        }
        appLogRepository.recordOperation(
            AppLogType.METADATA, TAG, "Tag write $outcome",
            "$details\nstage=$stage\nelapsedMs=${(System.nanoTime() - started) / 1_000_000}\n" +
                accessTrace.joinToString("\n") +
                if (result is AudioTagWriteResult.Failed) "\n${result.error.stackTraceToString()}" else "",
            uri, when (result) {
                is AudioTagWriteResult.Success -> AppLogLevel.DEBUG
                is AudioTagWriteResult.PermissionRequired -> AppLogLevel.WARNING
                is AudioTagWriteResult.Failed -> AppLogLevel.ERROR
            }
        )
        result
    }

    private suspend fun readFromUri(
        uri: String,
        displayName: String,
        strict: Boolean,
        readPictures: Boolean,
        separator: String
    ): AudioTagData {
        val accessTrace = mutableListOf<String>()
        var stage = "open-readable-descriptor"
        try {
            fileAccess.openReadableDescriptor(uri) { if (accessTrace.size < 8) accessTrace += it }?.use { descriptor ->
                stage = "read-taglib"
                return AudioTagReader.read(
                    pfd = descriptor,
                    readPictures = readPictures,
                    multiValueSeparator = separator,
                    strict = strict
                ).copy(fileName = displayName).also { data ->
                    if (!appLogRepository.recordingState.value.active) return@also
                    appLogRepository.recordOperation(AppLogType.METADATA, TAG, "Audio tags read",
                        "uri=$uri\nname=$displayName\nstrict=$strict\ndurationMs=${data.durationMilliseconds}\n" +
                            "pictures=${data.pictures.map { it.type }}\nlyricsChars=${data.lyrics?.length ?: 0}\ncustomKeys=${data.customFields.map { it.key }}", uri)
                }
            }
            stage = "read-stream-cache"
            return readFromStreamCache(uri, displayName, strict, readPictures, separator)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            appLogRepository.recordOperation(AppLogType.METADATA, TAG, "Audio tag read failed",
                "uri=$uri\nname=$displayName\nstrict=$strict\nstage=$stage\n" +
                    accessTrace.joinToString("\n") + "\n${error.stackTraceToString()}", uri, AppLogLevel.ERROR)
            throw error
        }
    }

    private suspend fun readFromStreamCache(
        uriString: String,
        displayName: String,
        strict: Boolean,
        readPictures: Boolean,
        separator: String
    ): AudioTagData {
        val uri = uriString.toUri()
        if (uri.scheme != "content") {
            if (strict) throw IllegalStateException("Unable to open readable descriptor: $uriString")
            return AudioTagData(fileName = displayName)
        }

        val tempFile = CacheDirectories.createTemporary(context.cacheDir, CacheCategory.AUDIO, "audio-", ".tmp")

        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: run {
                if (strict) throw IllegalStateException("Unable to open input stream: $uriString")
                return AudioTagData(fileName = displayName)
            }

            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                return AudioTagReader.read(
                    pfd = descriptor,
                    readPictures = readPictures,
                    multiValueSeparator = separator,
                    strict = strict
                ).copy(fileName = displayName)
            }
        } finally {
            if (!CacheDirectories.release(tempFile)) {
                Log.w(TAG, "Unable to delete temp audio cache: ${tempFile.absolutePath}")
            }
        }
    }

    private companion object {
        const val TAG = "AudioTagRepository"
    }
}
