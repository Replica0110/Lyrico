package com.lonx.lyrico.ui.components.image

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.data.artwork.ArtistPosterReader
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.tag.ImageBytesFetcher
import com.lonx.lyrico.domain.poster.ResolvedArtistPoster
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.screens.edit.PicturePagerItem
import com.lonx.lyrico.ui.screens.edit.rememberPicturePages
import com.lonx.lyrico.ui.screens.edit.viewerCandidates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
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
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class ImageViewerSessionTest {
    private fun page(name: String, source: Any?) = PicturePagerItem(
        label = name,
        editLabel = name,
        source = source,
        isModified = false,
        onClick = {},
        onRevertClick = {},
    )

    @Test
    fun gallerySkipsEmptyAndInvalidPagesWithoutLosingTheSelectedImage() = runBlocking {
        val repeated = byteArrayOf(1, 2, 3)
        val candidates = listOf(
            page("Cover", repeated),
            page("Empty", null),
            page("Invalid", byteArrayOf(0)),
            page("Selected", repeated),
            page("Last", "https://example.org/poster.jpg"),
        ).viewerCandidates()
        val reads = mutableListOf<String>()
        val session = requireNotNull(resolveImageViewerSession(candidates, initialPage = 3) {
            reads += it.name
            it.takeUnless { image -> image.name == "Invalid" }
        })

        assertEquals(listOf("Selected", "Cover", "Invalid", "Last"), reads)
        assertEquals(listOf("page:0", "page:3", "page:4"), session.items.map { it.key })
        assertEquals(1, session.initialPage)
        assertEquals("Selected", session.items[session.initialPage].name)
    }

    @Test
    fun selectedPosterOpensBeforeOtherReadsAndRetainsItsSource() = runBlocking {
        val poster = ResolvedArtistPoster.File("Artist", "folder", "content://posters/2", "Artist.jpg", byteArrayOf(1))
        val candidates = listOf(page("Cover", byteArrayOf(2)), page("Artist", poster))
            .viewerCandidates()
        var first: ImageViewerItem? = null
        val session = requireNotNull(resolveImageViewerSession(candidates, 1, onSelected = {
            first = it.items.single()
        }) { image ->
            if (image.name == "Cover") assertTrue(first != null)
            image
        })
        assertSame(first, session.items[session.initialPage])
        val source = requireNotNull(first).source as ImageViewerSource.Bytes
        assertSame(poster.bytes, source.data)
        assertEquals(poster.uri, source.origin)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun swipingToAnExternalPosterReusesTheTargetPageRead() {
        val request = CoverRequest(Uri.parse("content://songs/42"), 1L, artistName = "Artist")
        val poster = ResolvedArtistPoster.File("Artist", "folder", "content://posters/2", "Artist.jpg", byteArrayOf(1))
        val slots = listOf(page("Cover", byteArrayOf(2)), page("Artist", request))
        var active by mutableStateOf(setOf(0))
        var reads = 0
        lateinit var pages: List<PicturePagerItem>
        withDialogs(UiEngine.MIUIX, content = {
            pages = rememberPicturePages(slots, active) {
                reads++
                poster
            }
        }) {
            assertEquals(0, reads)
            assertNull(pages[1].imageModel)
            active = setOf(0, 1)
            frames()
            assertSame(poster.bytes, pages[1].imageModel)
            active = setOf(1)
            frames()
            assertSame(poster, pages[1].source)
            assertSame(poster.bytes, pages.viewerCandidates()[1]?.model)
            assertEquals(1, reads)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun expandingGalleryKeepsSelectedPosterWhenCoverPrecedesIt() {
        val app = koinApplication {
            modules(module {
                single { ArtistPosterReader(RuntimeEnvironment.getApplication(), unused(), unused(), unused()) }
                single { unused<ImageBytesFetcher>() }
            })
        }
        val items = listOf(page("Cover", byteArrayOf(1)), page("Poster", byteArrayOf(2)))
            .viewerCandidates().filterNotNull()
        val messages = TopMessageState()
        var session by mutableStateOf(ImageViewerSession(listOf(items.last()), 0))
        try {
            withDialogs(UiEngine.MIUIX, content = {
                KoinIsolatedContext(app) {
                    CompositionLocalProvider(LocalTopMessages provides messages) {
                        ImageViewer(items = session.items, initialPage = session.initialPage, onDismiss = {})
                    }
                }
            }) {
                assertTrue("Poster" in texts())
                session = ImageViewerSession(items, 1)
                frames()
                assertTrue("Expanded gallery: ${texts()}", "Poster" in texts() && "2 / 2" in texts())
            }
        } finally {
            app.close()
        }
    }

    private inline fun <reified T> unused(): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            error("Unexpected read: ${method.name}")
        } as T

    @Test
    fun missingSelectedPosterDoesNotOpenOrResolveOtherImages() = runBlocking {
        val candidates = listOf(
            page("Cover", byteArrayOf(1)),
            page("Poster", byteArrayOf(2)),
            page("Empty", byteArrayOf()),
        ).viewerCandidates()
        val reads = mutableListOf<String>()
        for (index in 1..3) {
            assertNull(resolveImageViewerSession(candidates, index) {
                reads += it.name
                null
            })
        }
        assertEquals(listOf("Poster"), reads)
    }

    @Test
    fun artistPreviewDisablesDisplayFallbackWithoutChangingTheThumbnail() {
        val thumbnail = CoverRequest(Uri.parse("content://songs/42"), 1L, artistName = "Artist", fallbackToAny = true)
        val item = requireNotNull(ImageViewerItem.from(thumbnail, "Artist"))
        val request = (item.source as ImageViewerSource.Artwork).request
        assertFalse(request.fallbackToAny)
        assertEquals("Artist", request.artistName)
        assertTrue(thumbnail.fallbackToAny)
        val cover = thumbnail.copy(artistName = null)
        assertEquals(cover, ImageViewerItem.from(cover, "Album")?.model)
    }

    @Test
    fun cancellationStopsGalleryExpansion() {
        val candidates = listOf(page("Cover", byteArrayOf(1)), page("Poster", byteArrayOf(2))).viewerCandidates()
        assertThrows(CancellationException::class.java) {
            runBlocking {
                resolveImageViewerSession(candidates, 0) {
                    if (it.name == "Poster") throw CancellationException()
                    it
                }
            }
        }
    }
}
