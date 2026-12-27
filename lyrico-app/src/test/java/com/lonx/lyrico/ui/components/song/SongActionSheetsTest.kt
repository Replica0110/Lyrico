package com.lonx.lyrico.ui.components.song

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.playback.LocalPlayMusic
import com.lonx.lyrico.ui.playback.PreviewSong
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.TopMessageState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SongActionSheetsTest {
    @Test
    @Config(sdk = [28, 35])
    fun miuixSongActions() = checkActions(UiEngine.MIUIX)

    @Test
    fun saltSongActions() = checkActions(UiEngine.SALT)

    private fun checkActions(engine: UiEngine) {
        val song = SongListRow(
            id = 1, folderId = 1, mediaId = 1, source = "MEDIA_STORE", uri = "content://media/external/audio/media/1",
            filePath = "/Music/Original.flac", fileName = "Original.flac", fileSize = 0, fileExtension = "flac",
            title = "Track", artist = null, albumArtist = null, album = null,
            discNumber = null, trackerNumber = null, genre = null, date = null,
            durationMilliseconds = 0, bitrate = 0, sampleRate = 0, channels = 0,
            fileLastModified = 0, fileAdded = 0, titleGroupKey = "#", artistGroupKey = "#", albumGroupKey = "#",
        )
        var selected by mutableStateOf<SongListRow?>(null)
        var menu by mutableStateOf(false)
        var played: PreviewSong? = null
        var renaming by mutableStateOf(true)
        val renamed = mutableListOf<Pair<SongListRow, String>>()
        val deleted = mutableListOf<SongListRow>()
        val messages = TopMessageState()
        withDialogs(engine, content = {
            CompositionLocalProvider(LocalTopMessages provides messages, LocalPlayMusic provides { played = it }) {
                SongActionSheets(
                    selectedSong = selected,
                    showMenuSheet = menu,
                    showDetailSheet = false,
                    showDeleteDialog = !renaming && selected != null,
                    showRenameDialog = !menu && renaming && selected != null,
                    onDismissMenu = { menu = false }, onDismissMenuFinished = {}, onDismissDetail = {},
                    onDismissDelete = { selected = null },
                    onDismissRename = { selected = null },
                    onShowDetail = {}, onShowDelete = {}, onShowRename = {},
                    onDelete = deleted::add,
                    onRename = { target, name -> renamed.add(target to name) },
                )
            }
        }) {
            menu = true
            selected = song
            frames()
            click(activity.getString(R.string.menu_action_play))
            assertEquals(song.uri, played?.uri)
            assertEquals(song.title, played?.title)
            assertNull(played?.draftLyrics)
            selected = null
            frames()
            val cancel = activity.getString(R.string.cancel)
            val confirm = activity.getString(R.string.confirm)
            val summary = activity.getString(R.string.dialog_delete_file_content, song.fileName)
            fun closeThenConfirmAgain(first: String) {
                val title = activity.getString(if (renaming) R.string.dialog_rename_title else R.string.dialog_delete_file_title)
                val draft = inputs()
                assertTrue(title in texts())
                click(first)
                assertNull(selected)
                // Deliver the second tap before Compose has had a frame to update the button.
                click(confirm)
                if (engine == UiEngine.MIUIX) {
                    frames(3)
                    assertTrue(title in texts())
                    if (renaming) assertEquals(draft, inputs()) else assertTrue(summary in texts())
                }
                frames()
                assertFalse(title in texts())
                assertTrue(inputs().isEmpty())
            }

            selected = song
            frames()
            type("Draft")
            closeThenConfirmAgain(cancel)
            assertTrue(renamed.isEmpty())

            selected = song
            frames()
            assertEquals(listOf("Original"), inputs())
            type("Final")
            closeThenConfirmAgain(confirm)
            assertEquals(listOf(song to "Final.flac"), renamed)

            renaming = false
            selected = song
            frames()
            assertTrue(summary in texts())
            closeThenConfirmAgain(cancel)
            assertTrue(deleted.isEmpty())

            selected = song
            frames()
            closeThenConfirmAgain(confirm)
            assertEquals(listOf(song), deleted)
        }
    }
}
