package com.lonx.lyrico.ui.components.image

import android.app.Application
import android.net.Uri
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.ui.screens.edit.PicturePagerItem
import com.lonx.lyrico.ui.screens.edit.viewerCandidates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
    fun cancellationDoesNotPublishAPartialGallery() {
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
