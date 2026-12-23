package com.lonx.lyrico.data.song.scan

import android.app.Application
import android.net.Uri
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.dao.SongSyncInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class ScanTagReaderTest {
    private val request = LibraryScanRequest(fullRescan = false, ignoreShortAudio = true)

    @Test
    fun limitsReadAheadAndDeliversFailuresInFileOrder() = runBlocking {
        val fourthStarted = CompletableDeferred<Unit>()
        val failure = IllegalStateException("unreadable")
        val started = mutableListOf<Long>()
        val delivered = mutableListOf<Long>()
        withTimeout(5_000) {
            readScanTags((1L..9L).map { song(it) }, emptyMap(), request, read = { file ->
                started += file.mediaId
                when (file.mediaId) {
                    1L -> fourthStarted.await()
                    2L -> throw failure
                    4L -> fourthStarted.complete(Unit)
                }
                AudioTagData(title = file.fileName)
            }) { index, song, read ->
                val result = runCatching { (read as ScanTagRead.Pending).await() }
                if (index == 0) assertEquals(4, started.size)
                if (index == 1) assertSame(failure, result.exceptionOrNull())
                else assertEquals(song.songFile.fileName, result.getOrThrow().title)
                delivered += song.songFile.mediaId
            }
        }
        assertEquals((1L..9L).toList(), delivered)
        assertEquals(delivered.sorted(), started.sorted())
    }

    @Test
    fun sparseChangesStillReadFourFilesAheadInOrder() = runBlocking {
        val changed = listOf(1L, 5L, 9L, 13L, 17L)
        val songs = (1L..18L).map { song(it, duration = if (it == 8L) 45_000 else 0) }
        val existing = (1L..18L).map { info(it) }.filterNot { it.id in changed }.associateBy { it.uri }
        val fourthStarted = CompletableDeferred<Unit>()
        val started = mutableListOf<Long>()
        val delivered = mutableListOf<Long>()
        withTimeout(5_000) {
            readScanTags(songs, existing, request, read = { file ->
                started += file.mediaId
                if (file.mediaId == 1L) fourthStarted.await()
                if (file.mediaId == 13L) fourthStarted.complete(Unit)
                AudioTagData(title = file.fileName)
            }) { index, song, result ->
                val file = song.songFile
                delivered += file.mediaId
                when (file.mediaId) {
                    in changed -> assertEquals(file.fileName, (result as ScanTagRead.Pending).await().title)
                    8L -> assertEquals(ScanTagRead.ShortAudio(45_000), result)
                    else -> assertSame(ScanTagRead.Unchanged, result)
                }
                if (index == 0) assertEquals(changed.take(4), started.sorted())
            }
        }
        assertEquals(changed, started.sorted())
        assertEquals((1L..18L).toList(), delivered)
    }

    @Test
    fun readsOnlyChangedSongsAndRechecksTheirDuration() = runBlocking {
        val songs = (1L..6L).map { song(it) } + song(7, duration = 60_000)
        val existing = listOf(
            info(1), info(2).copy(durationMilliseconds = 60_000),
            info(3).copy(fileSize = 1, durationMilliseconds = 50_000),
            info(4).copy(fileLastModified = 42), info(5).copy(filePath = "old")
        ).associateBy { it.uri }
        suspend fun scan(options: LibraryScanRequest): List<Long> {
            val ids = mutableListOf<Long>()
            readScanTags(songs, existing, options, read = { AudioTagData() }) { _, song, read ->
                when (read) {
                    is ScanTagRead.Pending -> {
                        read.await()
                        ids += read.existingId
                    }
                    ScanTagRead.Unchanged -> assertTrue(
                        song.songFile.mediaId == 1L || !options.ignoreShortAudio && song.songFile.mediaId == 2L
                    )
                    is ScanTagRead.ShortAudio -> {
                        assertTrue(options.ignoreShortAudio)
                        assertEquals(60_000L, read.duration)
                        assertTrue(song.songFile.mediaId in listOf(2L, 7L))
                    }
                }
            }
            return ids
        }
        assertEquals(listOf(3L, 4L, 5L, 0L), scan(request))
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 0L), scan(request.copy(fullRescan = true)))
        assertEquals(listOf(3L, 4L, 5L, 0L, 0L), scan(request.copy(ignoreShortAudio = false)))
    }

    @Test
    fun cancellationAndWriteFailureStopPendingReads() = runBlocking {
        for (failure in listOf(CancellationException("cancel"), IllegalStateException("write"))) {
            var active = 0
            val otherStarted = CompletableDeferred<Unit>()
            val thrown = runCatching {
                withTimeout(5_000) {
                    readScanTags((1L..8L).map { song(it) }, emptyMap(), request, read = { file ->
                        if (file.mediaId == 1L) {
                            otherStarted.await()
                            if (failure is CancellationException) throw failure
                            AudioTagData()
                        } else {
                            active++
                            otherStarted.complete(Unit)
                            try {
                                awaitCancellation()
                            } finally {
                                active--
                            }
                        }
                    }) { _, _, read ->
                        (read as ScanTagRead.Pending).await()
                        throw failure
                    }
                }
            }.exceptionOrNull()
            assertEquals(failure::class, thrown!!::class)
            assertEquals(failure.message, thrown.message)
            assertEquals(0, active)
        }
    }

    private fun song(id: Long, duration: Long = 0) = SafScannedSongFile(
        SongFile(id, Uri.parse("content://music/$id"), "/$id.mp3", "$id.mp3", 10, 10, duration, 1024),
        rootFolderId = 1,
        folderPath = "/"
    )

    private fun info(id: Long) =
        SongSyncInfo(id, "content://music/$id", "/$id.mp3", 10, 1024, 90_000, 1, "SAF")
}
