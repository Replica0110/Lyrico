package com.lonx.lyrico.ui.components.library

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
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
class AlbumActionBottomSheetTest {
    @Test
    @Config(sdk = [28, 35])
    fun miuixAlbumActions() = checkActions(UiEngine.MIUIX)

    @Test
    fun saltAlbumActions() = checkActions(UiEngine.SALT)

    private fun checkActions(engine: UiEngine) {
        val first = AlbumEntity(id = 13, name = "Morning", albumArtist = null, normalizedKey = "morning", songCount = 4)
        val second = AlbumEntity(id = 29, name = "Evening", albumArtist = null, normalizedKey = "evening", songCount = 12)
        var selected by mutableStateOf<AlbumEntity?>(null)
        val deleted = mutableListOf<Long>()
        val shared = mutableListOf<Long>()
        val calculated = mutableListOf<Long>()
        withDialogs(engine, content = {
            AlbumActionBottomSheet(
                album = selected,
                isCalculatingReplayGain = false,
                onDismissRequest = { selected = null },
                onShare = shared::add,
                onDelete = deleted::add,
                onCalculateReplayGain = calculated::add,
            )
        }) {
            val title = activity.getString(R.string.dialog_delete_album_title)
            val cancel = activity.getString(R.string.cancel)
            val confirm = activity.getString(R.string.confirm)
            fun summary(album: AlbumEntity) =
                activity.getString(R.string.dialog_delete_album_content, album.songCount, album.name)

            fun choose(album: AlbumEntity, action: Int) {
                selected = album
                frames()
                assertTrue(album.name in texts())
                click(activity.getString(action))
                assertNull("The caller clears its selection when the menu closes", selected)
            }

            fun checkExit(album: AlbumEntity) {
                if (engine == UiEngine.MIUIX) {
                    frames(3)
                    assertTrue("Confirmation vanished without an exit", title in texts())
                }
                repeat(36) {
                    val labels = texts()
                    if (title in labels) assertTrue("Lost the pending album during exit", summary(album) in labels)
                    frames(1)
                }
                assertFalse(title in texts())
                assertFalse(summary(album) in texts())
            }

            choose(first, R.string.menu_action_delete_album)
            frames()
            assertTrue(summary(first) in texts())
            assertTrue(deleted.isEmpty())
            click(cancel)
            checkExit(first)
            assertTrue(deleted.isEmpty())

            // Cancel as soon as the dialog opens and select a different album before the old exit ends.
            choose(first, R.string.menu_action_delete_album)
            for (frame in 1..36) {
                frames(1)
                if (cancel in texts()) break
            }
            click(cancel)
            frames(2)
            choose(second, R.string.menu_action_delete_album)
            frames()
            assertFalse(summary(first) in texts())
            assertTrue(summary(second) in texts())
            assertTrue(deleted.isEmpty())
            click(confirm)
            // Two taps can arrive before the next recomposition removes the confirm action.
            if (confirm in texts()) click(confirm)
            checkExit(second)
            assertEquals(listOf(second.id), deleted)

            choose(first, R.string.menu_action_share_album)
            frames()
            assertEquals(listOf(first.id), shared)
            assertFalse(title in texts())
            choose(second, R.string.menu_action_calculate_album_replay_gain)
            frames()
            assertEquals(listOf(second.id), calculated)
            assertFalse(title in texts())
            assertEquals(listOf(second.id), deleted)
        }
    }
}
