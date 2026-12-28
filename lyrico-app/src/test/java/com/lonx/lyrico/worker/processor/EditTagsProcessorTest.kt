package com.lonx.lyrico.worker.processor

import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.tag.AudioTagMutation
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.data.song.tag.AudioTagWriteResult
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditTagsProcessorTest {
    private val song = SongEntity(
        folderId = 1, mediaId = 1, filePath = "song.flac", fileName = "song.flac", uri = "content://song/1",
    )
    private val item = BatchTaskItemEntity(
        itemId = "item", taskId = "task", mediaId = song.mediaId, songUri = song.uri, filePath = song.filePath,
        fileName = song.fileName, status = BatchTaskStatus.RUNNING, progress = null, resultJson = null,
        errorMessage = null, createdAt = 0, updatedAt = 0,
    )
    private val writes = mutableListOf<AudioTagMutation>()
    private val synchronizedLyrics = mutableListOf<String?>()
    private var original: String? = "[00:01.00]Old"
    private val tags = object : AudioTagRepository {
        override suspend fun read(uri: String, options: AudioTagReadOptions) =
            AudioTagData(title = "Unchanged", lyrics = original)

        override suspend fun write(
            uri: String, mutation: AudioTagMutation, readBackPictures: Boolean,
        ): AudioTagWriteResult {
            writes += mutation
            val lyrics = mutation.updates.getValue("LYRICS").ifEmpty { null }
            return AudioTagWriteResult.Success(AudioTagData(title = "Unchanged", lyrics = lyrics))
        }
    }
    private val library = stub<SongLibraryRepository> { method, args ->
        when (method) {
            "getSongByUri" -> song
            "synchronizeSavedTags" -> {
                synchronizedLyrics += (args[1] as AudioTagData).lyrics
                song
            }
            else -> error(method)
        }
    }
    private val log = stub<AppLogRepository> { method, _ -> check(method == "log") }
    private val processor = EditTagsProcessor(library, tags, SaveAudioTagsUseCase(library, tags, log))

    @Test
    fun shiftsTheReplacementOnceWithOrWithoutExistingLyrics() = runBlocking {
        val config = EditTagsTaskConfig(lyrics = "[00:05.00]New", lyricsOffset = "-500")
        processor.process(task(config), item)
        original = null
        processor.process(task(config), item)
        val expected = "[00:04.500]New"
        assertEquals(List(2) { AudioTagMutation(mapOf("LYRICS" to expected)) }, writes)
        assertEquals(listOf(expected, expected), synchronizedLyrics)
    }

    @Test
    fun clearingLyricsRemovesTheTagEvenWithAnOffset() = runBlocking {
        processor.process(task(EditTagsTaskConfig(lyrics = "", lyricsOffset = "1000")), item)
        assertEquals(AudioTagMutation(mapOf("LYRICS" to "")), writes.single())
        assertEquals(listOf<String?>(null), synchronizedLyrics)
    }

    @Test
    fun keepingBothFieldsSkipsTheWriteAndLibraryUpdate() = runBlocking {
        val result = runCatching { processor.process(task(EditTagsTaskConfig()), item) }
        assertTrue(result.exceptionOrNull() is BatchTaskSkippedException)
        assertTrue(writes.isEmpty())
        assertTrue(synchronizedLyrics.isEmpty())
    }

    private fun task(config: EditTagsTaskConfig) = BatchTaskEntity(
        taskId = item.taskId, type = BatchTaskType.EDIT_TAGS, status = BatchTaskStatus.RUNNING,
        total = 1, current = 0, successCount = 0, failureCount = 0, skippedCount = 0,
        currentFile = null, configJson = Json.encodeToString(config), workId = null,
        startedAt = null, finishedAt = null, createdAt = 0, updatedAt = 0, errorMessage = null,
    )

    private inline fun <reified T> stub(crossinline call: (String, Array<out Any?>) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            call(method.name, args.orEmpty())
        } as T
}
