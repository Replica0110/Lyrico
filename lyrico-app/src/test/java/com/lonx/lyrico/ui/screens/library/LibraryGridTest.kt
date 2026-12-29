package com.lonx.lyrico.ui.screens.library

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.artist.artistInitial
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.library.AlbumGridItem
import org.junit.Assert.assertEquals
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
class LibraryGridTest {
    @Test
    fun sectionStartsFollowTheFirstRowAtEachColumnCount() {
        val names = listOf("A", "A", "B", "C", "C", "D")
        assertEquals(mapOf("A" to 0, "B" to 2, "C" to 2, "D" to 4), gridSectionStarts(names, 2) { it })
        assertEquals(mapOf("A" to 0, "B" to 0, "C" to 3, "D" to 3), gridSectionStarts(names, 3) { it })
    }

    @Test
    fun artistPlaceholderKeepsTheFirstCharacterIntact() {
        assertEquals("陈", artistInitial(" 陈奕迅"))
        assertEquals("e\u0301", artistInitial("e\u0301cho"))
        assertEquals("🎤", artistInitial("🎤 Artist"))
    }

    @Test
    fun miuixGrid() = checkGrid(UiEngine.MIUIX)

    @Test
    fun saltGrid() = checkGrid(UiEngine.SALT)

    private fun checkGrid(engine: UiEngine) {
        val albums = List(80) { index ->
            AlbumEntity(
                id = index.toLong(),
                name = "Album $index",
                albumArtist = "Artist $index",
                normalizedKey = index.toString(),
                songCount = 8,
                year = "2025-04-12",
            )
        }
        var columns by mutableIntStateOf(2)
        var width by mutableStateOf(360.dp)
        var reversed by mutableStateOf(false)
        var firstSize = IntSize.Zero
        var opened: AlbumEntity? = null
        var menu: AlbumEntity? = null
        lateinit var state: LazyGridState
        withDialogs(engine, content = {
            state = rememberLibraryGridState(reversed, albums.size)
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.requiredWidth(width).fillMaxHeight(),
                state = state,
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(if (reversed) albums.asReversed() else albums, key = { it.id }) { album ->
                    AlbumGridItem(
                        album = album,
                        columns = columns,
                        onClick = { opened = album },
                        onLongClick = { menu = album },
                        modifier = if (album.id == 0L) Modifier.onSizeChanged { firstSize = it } else Modifier,
                    )
                }
            }
        }) {
            val songCount = activity.getString(R.string.song_count, 8)
            for ((count, viewport) in listOf(2 to 360.dp, 2 to 300.dp, 3 to 360.dp, 4 to 360.dp)) {
                columns = count
                width = viewport
                frames(5)
                assertTrue(firstSize.width > 0)
                assertEquals(count == 2 && viewport == 360.dp, firstSize.width > firstSize.height)
                assertTrue("Artist 0" in texts())
                assertTrue(songCount in texts())
                assertTrue("2025" in texts())
                opened = null
                if (count == 3) {
                    val title = findLabel("Album 0")
                    val card = generateSequence(title) { it.parent }.first { SemanticsActions.OnClick in it.config }
                    // 按压底色向两侧各扩 4dp，标题仍从页面边距 20dp 加 3dp 处开始。
                    assertEquals(firstSize.width + 8f, card.boundsInRoot.width, 1f)
                    assertEquals(23f, title.boundsInRoot.left, 1f)
                    hold("Album 0") { frames(40) }
                    assertEquals(albums.first(), menu)
                    assertNull(opened)
                }
                click("Album 0")
                assertEquals(albums.first(), opened)
            }
            state.requestScrollToItem(12, 5)
            frames(5)
            reversed = true
            frames(5)
            assertEquals(12, state.firstVisibleItemIndex)
            assertEquals(5, state.firstVisibleItemScrollOffset)
            assertTrue("Album 67" in texts())
        }
    }
}
