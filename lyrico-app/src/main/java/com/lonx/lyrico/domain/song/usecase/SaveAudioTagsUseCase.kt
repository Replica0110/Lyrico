package com.lonx.lyrico.domain.song.usecase

import android.content.IntentSender
import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.log.recordOperation
import com.lonx.lyrico.data.log.withLogOperation
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.tag.AudioTagMutation
import com.lonx.lyrico.data.song.tag.AudioTagMutationFactory
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.data.song.tag.AudioTagWriteResult
import com.lonx.lyrico.data.song.tag.PictureUpdate
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SaveAudioTagsUseCase(
    private val songLibraryRepository: SongLibraryRepository,
    private val audioTagRepository: AudioTagRepository,
    private val appLogRepository: AppLogRepository
) {
    // 同一 URI 的复查、写入和曲库同步串行执行，固定数量的锁避免长期持有歌曲 URI。
    private val writeLocks = Array(64) { Mutex() }

    suspend fun patch(
        uri: String,
        tagData: AudioTagData,
        checkCurrent: ((AudioTagData) -> Unit)? = null,
    ): SaveAudioTagsResult = invoke(uri, AudioTagMutationFactory.patch(tagData), checkCurrent = checkCurrent)

    suspend fun saveEdits(uri: String, original: AudioTagData, edited: AudioTagData): SaveAudioTagsResult =
        invoke(uri, AudioTagMutationFactory.changes(original, edited), readBackPictures = true)

    suspend fun replacePictures(uri: String, pictures: List<AudioPicture>): SaveAudioTagsResult =
        invoke(uri, AudioTagMutation(pictureUpdate = PictureUpdate.ReplaceAll(pictures)))

    suspend operator fun invoke(
        uri: String,
        mutation: AudioTagMutation,
        readBackPictures: Boolean = false,
        checkCurrent: ((AudioTagData) -> Unit)? = null,
    ): SaveAudioTagsResult = writeLocks[Math.floorMod(uri.hashCode(), writeLocks.size)].withLock {
        if (checkCurrent != null) {
            val options = AudioTagReadOptions(
                strict = true,
                readPictures = mutation.pictureUpdate != PictureUpdate.Unchanged,
            )
            checkCurrent(audioTagRepository.read(uri, options))
        }
        // 歌词写入开始后需完成回读和曲库同步，排队和复查阶段仍可取消。
        currentCoroutineContext().ensureActive()
        if ("LYRICS" in mutation.updates && mutation.pictureUpdate == PictureUpdate.Unchanged) {
            withContext(NonCancellable) { save(uri, mutation, readBackPictures) }
        } else {
            save(uri, mutation, readBackPictures)
        }
    }

    private suspend fun save(
        uri: String,
        mutation: AudioTagMutation,
        readBackPictures: Boolean
    ): SaveAudioTagsResult = withLogOperation("save-metadata") {
        val result = audioTagRepository.write(uri, mutation, readBackPictures)
        val savedData = when (result) {
            is AudioTagWriteResult.Success -> result.savedData
            is AudioTagWriteResult.PermissionRequired ->
                return@withLogOperation SaveAudioTagsResult.PermissionRequired(result.intentSender)
            is AudioTagWriteResult.Failed ->
                result.savedData ?: return@withLogOperation SaveAudioTagsResult.Failed(result.error)
        }

        // 文件已写入但回读发现部分字段不符时，仍用真实文件状态同步媒体库。
        val updatedSong = try {
            songLibraryRepository.synchronizeSavedTags(uri, savedData)
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            appLogRepository.recordOperation(
                AppLogType.DATABASE, "SaveMetadata", "File saved but library update failed",
                "uri=$uri\nstage=update-library-index\nfileWriteSucceeded=true\n${error.stackTraceToString()}",
                uri, AppLogLevel.ERROR
            )
            throw error
        }
        if (result is AudioTagWriteResult.Failed) return@withLogOperation SaveAudioTagsResult.Failed(result.error)
        appLogRepository.recordOperation(
            AppLogType.METADATA, "SaveMetadata", "Metadata save completed",
            "uri=$uri\nfileWriteSucceeded=true\nlibraryUpdated=${updatedSong != null}", uri, AppLogLevel.INFO
        )
        SaveAudioTagsResult.Success(song = updatedSong, tagData = savedData)
    }
}

sealed interface SaveAudioTagsResult {
    data class Success(
        val song: SongEntity?,
        val tagData: AudioTagData
    ) : SaveAudioTagsResult

    data class PermissionRequired(
        val intentSender: IntentSender
    ) : SaveAudioTagsResult

    data class Failed(
        val error: Throwable
    ) : SaveAudioTagsResult
}
