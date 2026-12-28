package com.lonx.lyrico.ui.screens.artist.poster

import android.app.Application
import android.view.ViewGroup
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.descendants
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.ArtistPosterFile
import com.lonx.lyrico.data.artwork.ArtistPosterReader
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.tag.ImageBytesFetcher
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.TopMessageState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtistPosterFileMenuTest {
    @Test
    fun glassRenameUsesViewerWindow() = checkRename(UiEngine.MIUIX, glass = true)

    @Test
    fun regularRenameKeepsViewerOpen() = checkRename(UiEngine.MIUIX, glass = false)

    @Test
    fun saltRenameKeepsViewerOpen() = checkRename(UiEngine.SALT, glass = false)

    private fun checkRename(engine: UiEngine, glass: Boolean) {
        val app = koinApplication {
            modules(module {
                single { ArtistPosterReader(RuntimeEnvironment.getApplication(), unused(), unused(), unused()) }
                single { unused<ImageBytesFetcher>() }
            })
        }
        val messages = TopMessageState()
        val first = ArtistPosterFile("content://posters/1", "B.jpg", 1L)
        val selected = ArtistPosterFile("content://posters/2", "C.jpg", 2L)
        val renamed = selected.copy(uri = "content://posters/3", name = "A.jpg")
        var folder by mutableStateOf(ArtistPosterFolder("content://posters", "Posters", listOf(first, selected)))
        var menu by mutableStateOf(true)
        var saved: ((ArtistPosterFile) -> Unit)? = null
        try {
            withDialogs(engine, UiAppearanceSettings(miuixGlass = glass), content = {
                KoinIsolatedContext(app) {
                    CompositionLocalProvider(LocalTopMessages provides messages) {
                        ArtistPosterFileMenu(
                            state = ArtistPosterFoldersUiState(folder = folder, isLoading = false),
                            file = selected,
                            show = menu,
                            onDismissRequest = { menu = false },
                            onArtistDetails = {},
                            onRename = { target, stem, done ->
                                assertEquals(selected, target)
                                assertEquals("A", stem)
                                saved = done
                            },
                            onDeleteRequest = {},
                            onCropRequest = {},
                            onCrop = { _, _ -> },
                        )
                    }
                }
            }) {
                val rename = activity.getString(R.string.action_rename)
                val title = activity.getString(R.string.dialog_rename_title)
                fun root(label: String) = generateSequence(findLabel(label)) { it.parent }.last().id
                fun openRename() {
                    click(activity.getString(R.string.cd_more_actions))
                    // 普通 Miuix 在预览窗口测得按钮位置后才会创建菜单窗口。
                    frames(2)
                    val decor = ShadowDialog.getShownDialogs().first { it.isShowing }.window!!.decorView as ViewGroup
                    decor.descendants.filterIsInstance<ViewRootForTest>().forEach { it.measureAndLayoutForTest() }
                    frames()
                    val options = nodes(includeMenu = true)
                    val item = options.lastOrNull {
                        it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text == rename }
                    } ?: error("Missing $rename in ${texts()}")
                    click(item)
                    frames()
                    assertEquals(listOf("C"), inputs())
                }

                click(rename)
                frames()
                assertEquals(listOf("C"), inputs())
                assertFalse("2 / 2" in texts())
                click(activity.getString(R.string.cancel))
                frames()
                menu = true
                frames()
                click(activity.getString(R.string.poster_view_artwork))
                frames()
                val viewer = root("2 / 2")
                openRename()
                if (glass) assertEquals(viewer, root(title))
                type("B")
                assertTrue(activity.getString(R.string.poster_rename_invalid) in texts())
                pressBack()
                frames()
                assertTrue(inputs().isEmpty())
                assertEquals(viewer, root("2 / 2"))
                assertTrue(selected.name in texts())

                openRename()
                type("A")
                click(activity.getString(R.string.confirm))
                frames()
                assertTrue(inputs().isEmpty())
                assertEquals(viewer, root("2 / 2"))
                checkNotNull(saved)(renamed)
                folder = folder.copy(posters = listOf(first, renamed))
                frames()
                assertEquals(viewer, root("2 / 2"))
                assertTrue(renamed.name in texts())
                folder = folder.copy(posters = listOf(renamed, first))
                frames()
                assertEquals(viewer, root("1 / 2"))
                assertTrue(renamed.name in texts())
                pressBack()
                frames()
                assertFalse(title in texts())
                assertFalse("1 / 2" in texts())
            }
        } finally {
            app.close()
        }
    }

    private inline fun <reified T> unused(): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            error("Unexpected read: ${method.name}")
        } as T
}
