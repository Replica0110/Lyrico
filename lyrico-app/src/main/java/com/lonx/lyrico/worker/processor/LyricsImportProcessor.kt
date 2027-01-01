package com.lonx.lyrico.worker.processor

import android.content.Context
import androidx.core.net.toUri
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.lyrics.LyricsFileIndex
import com.lonx.lyrico.data.lyrics.LyricsFileTransfer
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.data.song.tag.matchesTagValue
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsResult
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException

@Serializable
internal data class LyricsImportTaskConfig(
    val sourceTreeUri: String? = null,
    val overwrite: Boolean = false,
)

internal class LyricsImportProcessor(
    private val context: Context,
    private val songLibraryRepository: SongLibraryRepository,
    private val audioTagRepository: AudioTagRepository,
    private val saveAudioTagsUseCase: SaveAudioTagsUseCase,
) : BatchTaskProcessor {
    private val index = LyricsFileIndex(context)

    override suspend fun process(
        task: BatchTaskEntity,
        item: BatchTaskItemEntity,
        onProgress: suspend (Float) -> Unit,
    ): BatchTaskProcessResult {
        val config = task.configJson?.let { Json.decodeFromString<LyricsImportTaskConfig>(it) }
            ?: throw BatchTaskSkippedException("No config")
        val song = songLibraryRepository.getSongByUri(item.songUri)
            ?: throw BatchTaskSkippedException("Song not found")
        val original = audioTagRepository.read(song.uri, AudioTagReadOptions(strict = true, readPictures = false))
        if (!config.overwrite) skipIfLyricsExist(original)
        if (original.fileName.isBlank()) throw IOException(context.getString(R.string.audio_name_unavailable))

        val matches = index.find(song.uri.toUri(), original.fileName, config.sourceTreeUri?.toUri())
        if (matches.isEmpty()) throw BatchTaskSkippedException("No matching lyrics file")
        val source = matches.singleOrNull() ?: throw BatchTaskSkippedException("Multiple matching lyrics files")
        val lyrics = LyricsFileTransfer.read(context, source, forBatch = true)
            ?: throw BatchTaskSkippedException("Lyrics file is empty")
        currentCoroutineContext().ensureActive()
        val saved = saveAudioTagsUseCase.patch(song.uri, AudioTagData(lyrics = lyrics)) { current ->
            if (current.fileName.isBlank()) throw IOException(context.getString(R.string.audio_name_unavailable))
            if (current.fileName != original.fileName) throw BatchTaskSkippedException("Audio file name changed")
            if (!config.overwrite) skipIfLyricsExist(current)
            if (matchesTagValue("LYRICS", lyrics, current.lyrics.orEmpty())) {
                throw BatchTaskSkippedException("Imported lyrics are unchanged")
            }
        }
        when (saved) {
            is SaveAudioTagsResult.Success -> return BatchTaskProcessResult()
            is SaveAudioTagsResult.PermissionRequired ->
                throw IOException(context.getString(R.string.permission_denied_cannot_save))
            is SaveAudioTagsResult.Failed ->
                throw IOException(context.getString(R.string.msg_import_lyrics_failed), saved.error)
        }
    }
}
