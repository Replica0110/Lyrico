package com.lonx.lyrico.worker.processor

import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.rename.CharacterMappingRule
import com.lonx.lyrico.data.song.file.RenameSongFileResult
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.domain.rename.FileNameSanitizer
import com.lonx.lyrico.domain.rename.FormatParser
import com.lonx.lyrico.domain.song.usecase.RenameSongUseCase
import kotlinx.serialization.Serializable

@Serializable
data class RenameFilesTaskConfig(
    val renameFormat: String,
    val characterMappingRules: List<CharacterMappingRule> = emptyList()
)

@Serializable
data class RenameFilesTaskResult(
    val originalUri: String? = null,
    val newUri: String? = null,
    val originalPath: String? = null,
    val newPath: String
)

class RenameFilesProcessor(
    private val songLibraryRepository: SongLibraryRepository,
    private val renameSongUseCase: RenameSongUseCase,
    private val audioTagRepository: AudioTagRepository
) : BatchTaskProcessor {

    override suspend fun process(
        task: BatchTaskEntity,
        item: BatchTaskItemEntity,
        onProgress: suspend (Float) -> Unit
    ): BatchTaskProcessResult {
        val config = task.configJson?.let {
            kotlinx.serialization.json.Json.decodeFromString<RenameFilesTaskConfig>(it)
        } ?: throw BatchTaskSkippedException("No config")

        val song = songLibraryRepository.getSongsByUris(listOf(item.songUri)).singleOrNull()
            ?: throw BatchTaskSkippedException("Song not found")

        val tagData = audioTagRepository.read(song.uri, AudioTagReadOptions(strict = true, readPictures = false))

        val tokens = FormatParser.parseFormat(config.renameFormat)
        var newFileName = FormatParser.buildFileName(tokens, tagData)
        newFileName = FileNameSanitizer.sanitize(newFileName, config.characterMappingRules)

        if (newFileName.isEmpty()) {
            newFileName = song.fileName.substringBeforeLast(".")
        }

        val extension = song.fileName.substringAfterLast(".", missingDelimiterValue = "")
        if (extension.isNotEmpty()) {
            newFileName = "$newFileName.$extension"
        }

        if (newFileName == song.fileName) {
            throw BatchTaskSkippedException("Same file name")
        }

        val result = renameSongUseCase(song, newFileName)
        if (result !is RenameSongFileResult.Success) {
            throw Exception("Failed to rename file", (result as? RenameSongFileResult.Failed)?.throwable)
        }

        return BatchTaskProcessResult(
            resultJson = kotlinx.serialization.json.Json.encodeToString(
                RenameFilesTaskResult.serializer(),
                RenameFilesTaskResult(
                    originalUri = result.oldUri,
                    newUri = result.newUri,
                    originalPath = song.filePath,
                    newPath = result.newFilePath
                )
            ),
            updatedFilePath = result.newFilePath,
            updatedFileName = result.newFileName
        )
    }

}
