package com.lonx.audiotag.internal

import com.lonx.audiotag.model.AudioPictureSupport
import com.lonx.audiotag.model.AudioTagKeys
import com.lonx.audiotag.model.CustomTagField
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeMetadataTest {
    private fun metadata(
        vararg properties: Pair<String, Array<String>>,
        stars: Int = -1,
        support: Int = 2
    ) = NativeMetadata(
        120000, 320, 44100, 2, stars, support, hashMapOf(*properties), emptyArray()
    ).toAudioTagData(" & ")

    @Test
    fun displayValuesKeepRawArraysAndOnlyExposeCustomFieldsOnce() {
        val data = metadata(
            "ARTIST" to arrayOf(" Alice", "", "李 🎵"),
            "TRCK" to arrayOf("03/12"),
            "TPOS" to arrayOf("2/3"),
            "LYRICS" to arrayOf(" "),
            "USLT" to arrayOf("歌词"),
            "LABEL" to arrayOf("one", "two")
        )
        assertEquals("Alice & 李 🎵", data.artist)
        assertArrayEquals(arrayOf(" Alice", "", "李 🎵"), data.rawProperties?.get("ARTIST"))
        assertEquals("3", data.trackNumber)
        assertEquals(2, data.discNumber)
        assertEquals("歌词", data.lyrics)
        assertEquals(listOf(CustomTagField("LABEL", "one; two")), data.customFields)
    }

    @Test
    fun independentFallbacksAreNeverClearedAsAliases() {
        val data = metadata("MOOD" to arrayOf("Blue"), "DESCRIPTION" to arrayOf("Notes"))
        assertEquals("Blue", data.genre)
        assertEquals("Notes", data.comment)
        val updates = AudioTagKeys.expandUpdates(mapOf("GENRE" to "", "COMMENT" to "New"))
        assertEquals(mapOf("GENRE" to "", "TCON" to "", "COMMENT" to "New", "COMM" to ""), updates)
        assertTrue(AudioTagKeys.isReserved(" unsynced lyrics "))
        assertFalse(AudioTagKeys.isReserved("LABEL"))
    }

    @Test
    fun nativeRatingAndExplicitClearTakePrecedenceOverLegacyRatings() {
        val legacy = "RATING" to arrayOf("60")
        assertEquals(3, metadata(legacy).rating)
        assertEquals(4, metadata("POPM" to arrayOf("user|196|37")).rating)
        assertEquals(5, metadata(legacy, stars = 5).rating)
        assertNull(metadata(legacy, stars = 0).rating)
    }

    @Test
    fun pictureModesAndArtistMatchingUseTheNativeContract() {
        assertTrue(AudioTagKeys.isReserved("Cover Art (Front)"))
        assertTrue(AudioTagKeys.isReserved("Cover Art (Back)"))
        assertEquals(AudioPictureSupport.CoverOnly, metadata(support = 0).pictureSupport)
        assertEquals(AudioPictureSupport.FrontAndBack, metadata(support = 1).pictureSupport)
        assertTrue(metadata(support = 2).supportsTypedPictures)
        assertEquals(0, NativeMetadata.ownerRank("　Artist　", "artist"))
        assertEquals(1, NativeMetadata.ownerRank("　", "Artist"))
        assertEquals(2, NativeMetadata.ownerRank("Other", "Artist"))
    }
}
