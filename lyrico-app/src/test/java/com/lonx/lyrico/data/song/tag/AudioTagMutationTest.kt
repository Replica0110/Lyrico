package com.lonx.lyrico.data.song.tag

import com.lonx.audiotag.model.AudioPicture
import com.lonx.audiotag.model.AudioPictureSupport
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.CustomTagField
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTagMutationTest {
    private val cover = AudioPicture(byteArrayOf(1))
    private val back = AudioPicture(byteArrayOf(2), pictureType = AudioPictureType.BackCover.tagLibName)
    private val poster = AudioPicture(byteArrayOf(3), description = "A", pictureType = AudioPictureType.Artist.tagLibName)
    private val resolver = PictureMutationResolver(object : ImageBytesFetcher {
        override suspend fun fetch(source: String): ByteArray = cover.data
    }, ImageMimeTypeDetector())

    @Test
    fun `pasted track numbers preserve totals and compare as numbers`() {
        val original = AudioTagData(trackNumber = "1")
        val changes = AudioTagMutationFactory.changes(original, original.copy(trackNumber = " 2 "))
        assertEquals(mapOf("TRACKNUMBER" to "2"), changes.updates)
        val saved = AudioTagData(trackNumber = "2", rawProperties = mapOf("TRACKNUMBER" to arrayOf("2/09")))
        assertNull(changes.firstMismatch(saved, null))
    }

    @Test
    fun `editing the title leaves multi-value tags totals rating and pictures alone`() {
        val original = AudioTagData(
            title = "Original", artist = "A & B", trackNumber = "1", rating = 5,
            customFields = listOf(CustomTagField("LABEL", "one; two")),
            rawProperties = mapOf(
                "ARTIST" to arrayOf("A", "B"),
                "LABEL" to arrayOf("one", "two"),
                "TRACKNUMBER" to arrayOf("01/10")
            ),
            pictures = listOf(cover, poster),
            pictureSupport = AudioPictureSupport.Typed
        )

        assertTrue(AudioTagMutationFactory.changes(original, original.copy()).isEmpty())
        val mutation = AudioTagMutationFactory.changes(original, original.copy(title = "Edited"))
        assertEquals(AudioTagMutation(mapOf("TITLE" to "Edited")), mutation)
    }

    @Test
    fun `explicit clears differ from absent patch fields and reserved custom names cannot override them`() {
        val original = AudioTagData(
            lyrics = "Old lyrics", rating = 3, discNumber = 1,
            customFields = listOf(CustomTagField("X-OLD", "old"), CustomTagField("X-KEEP", "one; two"))
        )
        val edited = original.copy(
            rating = null, discNumber = null,
            customFields = listOf(
                CustomTagField("x-keep", "one; two"), CustomTagField("X-New", "add"),
                CustomTagField("TITLE", "ignored"), CustomTagField("POPM", "ignored")
            )
        )
        assertEquals(
            AudioTagMutation(mapOf("DISCNUMBER" to "", "X-OLD" to "", "X-NEW" to "add"), rating = 0),
            AudioTagMutationFactory.changes(original, edited)
        )
        assertEquals(
            AudioTagMutation(mapOf("LYRICS" to ""), rating = 0),
            AudioTagMutationFactory.patch(AudioTagData(lyrics = "", rating = 0))
        )
    }

    @Test
    fun `cover replacement preserves back covers and artist posters but replaces MP4 artwork`() = runBlocking {
        val update = PictureUpdate.FrontCover("uri")
        val untyped = cover.copy(pictureType = AudioPictureType.Other.tagLibName)
        val mp4 = AudioTagData(pictures = listOf(untyped))
        assertEquals(listOf(cover), resolver.resolve(update) { mp4 })
        assertEquals(emptyList<AudioPicture>(), resolver.resolve(PictureUpdate.FrontCover("")) { mp4 })
        val ape = AudioTagData(pictures = listOf(cover, back), pictureSupport = AudioPictureSupport.FrontAndBack)
        assertEquals(listOf(back), resolver.resolve(PictureUpdate.FrontCover("")) { ape })
        val typed = AudioTagData(pictures = listOf(poster, untyped), pictureSupport = AudioPictureSupport.Typed)
        assertEquals(listOf(cover, poster, untyped), resolver.resolve(update) { typed })
        val loneOther = typed.copy(pictures = listOf(untyped))
        assertEquals(listOf(cover), resolver.resolve(update) { loneOther })
        val described = untyped.copy(description = "Booklet")
        assertEquals(listOf(cover, described), resolver.resolve(update) { typed.copy(pictures = listOf(described)) })
        val original = typed.copy(pictures = listOf(cover, untyped))
        val removed = AudioTagMutationFactory.changes(original, loneOther.copy(picUrl = ""))
        assertEquals(listOf(untyped), resolver.resolve(removed.pictureUpdate) { error("Redundant read") })
        val updated = AudioTagMutationFactory.changes(original, loneOther.copy(picUrl = "uri"))
        assertEquals(listOf(cover, untyped), resolver.resolve(updated.pictureUpdate) { error("Redundant read") })
    }

    @Test
    fun `explicitly emptied drafts never restore posters from disk when applying remote cover`() = runBlocking {
        val original = AudioTagData(pictures = listOf(poster), pictureSupport = AudioPictureSupport.Typed)
        val removed = original.copy(pictures = emptyList())
        val clear = AudioTagMutationFactory.changes(original, removed)
        val replace = AudioTagMutationFactory.changes(original, removed.copy(picUrl = "uri"))
        assertEquals(emptyList<AudioPicture>(), resolver.resolve(clear.pictureUpdate) { error("Redundant read") })
        assertEquals(listOf(cover), resolver.resolve(replace.pictureUpdate) { error("Redundant read") })
        assertNull(resolver.resolve(PictureUpdate.Unchanged) { error("Redundant read") })
    }

    @Test
    fun `verification checks written keys independently from fallback display values and normalization`() {
        val mutation = AudioTagMutation(
            mapOf("GENRE" to "", "TRACKNUMBER" to "2", "LYRICS" to "a\nb", "X-NEW" to "custom"),
            rating = 4
        )
        val saved = AudioTagData(
            genre = "Happy", trackNumber = "2", rating = 4,
            rawProperties = mapOf(
                "MOOD" to arrayOf("Happy"), "TRACKNUMBER" to arrayOf("02/10"),
                "LYRICS" to arrayOf("a\r\nb"), "X-NEW" to arrayOf("custom")
            )
        )
        assertNull(mutation.firstMismatch(saved, null))
        val alias = saved.copy(rawProperties = saved.rawProperties.orEmpty() + ("LYRIC" to arrayOf("old")))
        assertEquals("LYRICS", mutation.firstMismatch(alias, null))
        assertEquals("RATING", mutation.firstMismatch(saved.copy(rating = 3), null))
        assertEquals("X-NEW", mutation.firstMismatch(saved.copy(rawProperties = saved.rawProperties.orEmpty() - "X-NEW"), null))
        assertEquals("TRACKNUMBER", AudioTagMutation(mapOf("TRACKNUMBER" to "2/12")).firstMismatch(saved, null))
        val date = AudioTagMutation(mapOf("DATE" to "2025-01-01T01:02:03"))
        assertNull(date.firstMismatch(saved.copy(rawProperties = mapOf("DATE" to arrayOf("2025-01-01 01:02:03"))), null))
        assertEquals("DATE", date.firstMismatch(saved.copy(rawProperties = mapOf("DATE" to arrayOf("2025-01-02"))), null))
    }

    @Test
    fun `verification checks typed picture ownership and accepts MP4 without type`() {
        val typed = AudioTagData(pictures = listOf(cover, poster), pictureSupport = AudioPictureSupport.Typed)
        val mutation = AudioTagMutation()
        assertNull(mutation.firstMismatch(typed, listOf(poster, cover)))
        assertEquals("PICTURE", mutation.firstMismatch(typed, listOf(cover, poster.copy(description = "B"))))
        val mp4 = AudioTagData(pictures = listOf(cover.copy(pictureType = AudioPictureType.Other.tagLibName)))
        assertNull(mutation.firstMismatch(mp4, listOf(cover)))
        assertEquals("PICTURE", mutation.firstMismatch(mp4, emptyList()))
    }
}
