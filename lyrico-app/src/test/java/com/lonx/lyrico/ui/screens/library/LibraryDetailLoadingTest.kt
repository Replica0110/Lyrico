package com.lonx.lyrico.ui.screens.library

import android.app.Application
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.dao.ArtistCoverCandidateRow
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.screens.album.albumArtistRows
import com.lonx.lyrico.ui.screens.artist.ArtistTracks
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LibraryDetailLoadingTest {
    @Test
    fun selectionWhileCheckingTasksKeepsCallbacksMountedAfterSelectionEnds() {
        val query = CompletableDeferred<List<BatchTaskEntity>>()
        var queries = 0
        var selecting by mutableStateOf(false)
        var attached = false
        withDialogs(UiEngine.MIUIX, content = {
            val present = rememberDetailBatchActions(selecting) {
                queries++
                query.await()
            }
            SideEffect { attached = present }
        }) {
            assertEquals(1, queries)
            assertFalse(attached)
            selecting = true
            frames()
            assertTrue(attached)
            selecting = false
            query.complete(emptyList())
            frames()
            assertTrue(attached)
            assertEquals(1, queries)
        }
    }

    @Test
    fun onlyTasksWithProgressInSongActionsRestoreTheHost() {
        val restored = mutableSetOf<BatchTaskType>()
        var idle = true
        withDialogs(UiEngine.SALT, content = {
            val idleAttached = rememberDetailBatchActions(selecting = false) { emptyList() }
            SideEffect { idle = idleAttached }
            BatchTaskType.entries.forEach { type ->
                val attached = rememberDetailBatchActions(selecting = false) {
                    listOf(
                        BatchTaskEntity(
                            taskId = type.name, type = type, status = BatchTaskStatus.QUEUED,
                            total = 1, current = 0, successCount = 0, failureCount = 0, skippedCount = 0,
                            currentFile = null, configJson = null, workId = null, startedAt = null,
                            finishedAt = null, createdAt = 0, updatedAt = 0, errorMessage = null,
                        )
                    )
                }
                SideEffect { if (attached) restored.add(type) }
            }
        }) {
            assertFalse(idle)
            assertEquals(
                setOf(
                    BatchTaskType.MATCH_METADATA, BatchTaskType.MATCH_LYRICS, BatchTaskType.MATCH_COVER,
                    BatchTaskType.CONVERT_LYRICS_FORMAT, BatchTaskType.SCAN_REPLAY_GAIN,
                    BatchTaskType.IMPORT_LYRICS, BatchTaskType.EXPORT_LYRICS, BatchTaskType.EXPORT_COVER,
                ),
                restored,
            )
        }
    }

    @Test
    fun participatingArtistsKeepTheirOwnPosterCandidatesInLibraryOrder() {
        val artists = listOf(
            ArtistEntity(id = 2, name = "A", normalizedName = "a"),
            ArtistEntity(id = 1, name = "B", normalizedName = "b"),
        )
        val rows = albumArtistRows(artists, listOf(
            ArtistCoverCandidateRow(2, "content://music/7", 50),
            ArtistCoverCandidateRow(2, "content://music/3", 70),
            ArtistCoverCandidateRow(9, "content://music/8", 80),
        ))
        assertEquals(artists, rows.map { it.artist })
        assertEquals(listOf("content://music/7", "content://music/3"), rows[0].candidates.map { it.uri.toString() })
        assertEquals(listOf(50L, 70L), rows[0].candidates.map { it.lastUpdate })
        assertTrue(rows[1].candidates.isEmpty())
    }

    @Test
    fun posterCandidatesKeepTrackOrderAndModificationTimes() {
        val songs = listOf(7L, 2L, 6L).map { id ->
            SongListRow(
                id = id, folderId = 1, mediaId = id, source = "MEDIA_STORE", uri = "content://media/audio/$id",
                filePath = "/Music/$id.flac", fileName = "$id.flac", fileSize = 0, fileExtension = "flac",
                title = "Track", artist = null, albumArtist = null, album = null, discNumber = null,
                trackerNumber = null, genre = null, date = null, durationMilliseconds = 0, bitrate = 0,
                sampleRate = 0, channels = 0, fileLastModified = 100 + id, fileAdded = 0,
                titleGroupKey = "#", artistGroupKey = "#", albumGroupKey = "#",
            )
        }
        val tracks = ArtistTracks(songs)
        assertEquals(songs.map { it.uri }, tracks.candidates.map { it.uri.toString() })
        assertEquals(listOf(107L, 102L, 106L), tracks.candidates.map { it.lastUpdate })
    }
}
