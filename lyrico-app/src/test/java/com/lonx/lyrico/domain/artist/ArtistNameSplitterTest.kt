package com.lonx.lyrico.domain.artist

import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.CustomNoSplitArtist
import com.lonx.lyrico.domain.poster.ArtistPosterBatchEdit
import com.lonx.lyrico.domain.poster.ArtistPosterGrouping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistNameSplitterTest {
    @Test
    fun cleansEachNameBeforeFilteringAndDeduplicating() {
        val config = ArtistSplitConfig(customNoSplitArtists = listOf(CustomNoSplitArtist(name = "\uFEFF甲 & 乙")))
        val names = ArtistNameSplitter.splitArtists("主唱 / \uFEFF甲 & 乙 / \uFFFE / 客席\uFEFF / 客席", config)
        assertEquals(listOf("主唱", "甲 & 乙", "客席"), names)
    }

    @Test
    fun disabledSplittingStillCleansTheEdgesAndPreservesInteriorCharacters() {
        val config = ArtistSplitConfig(enabled = false)
        assertEquals(listOf("A / B\uFEFFC"), ArtistNameSplitter.splitArtists(" \uFEFF A / B\uFEFFC \uFFFE", config))
        assertTrue(ArtistNameSplitter.splitArtists("\uFEFF \uFFFE", config).isEmpty())
    }

    @Test
    fun guestPosterCanBeAddedMatchedAndRemovedUsingTheLibraryName() {
        val names = ArtistNameSplitter.splitArtists("主唱 / \uFEFF客席 / \uFEFF", ArtistSplitConfig())
        val main = AudioPicture(byteArrayOf(1), description = "主唱", pictureType = AudioPictureType.Artist.tagLibName)
        val source = AudioPicture(byteArrayOf(2))
        val owners = setOf("客席")
        val added = ArtistPosterBatchEdit.apply(listOf(main), names, owners, source)
        assertEquals(listOf("主唱", "客席"), added.map { it.description })
        val withBom = listOf(main, added.last().copy(description = " \uFEFF客席"))
        val guest = ArtistPosterGrouping.entries(withBom, names).last()
        assertEquals("客席", guest.artist)
        assertEquals(guest.ownerKey, ArtistPosterGrouping.ownerKeyOf("\uFEFF客席"))
        assertEquals(listOf(main), ArtistPosterBatchEdit.apply(withBom, names, owners, null))
    }

    @Test
    fun markerOnlyDescriptionUsesTheSoleArtist() {
        val names = ArtistNameSplitter.splitArtists("客席 / \uFEFF / 客席\uFEFF", ArtistSplitConfig())
        val picture = AudioPicture(byteArrayOf(1), description = "\uFEFF", pictureType = AudioPictureType.Artist.tagLibName)
        assertEquals("客席", ArtistPosterGrouping.entries(listOf(picture), names).single().artist)
    }
}
