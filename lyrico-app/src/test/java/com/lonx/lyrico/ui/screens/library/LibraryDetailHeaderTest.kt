package com.lonx.lyrico.ui.screens.library

import com.lonx.lyrico.data.db.dao.SongListRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryDetailHeaderTest {
    @Test
    fun missingDiscNumbersStaySeparateAndKeepDatabaseOrderForSwipeSelection() {
        val songs = listOf(
            track(1, null), track(2, 0), track(3, 1), track(4, 1), track(5, 3),
        )
        val sections = albumDiscSections(songs)
        assertEquals(listOf(null, 1, 3), sections.map { it.number })
        assertEquals(listOf(2, 2, 1), sections.map { it.songs.size })
        assertEquals(songs, sections.flatMap { it.songs })
        assertEquals(1, albumDiscSections(listOf(track(8, null), track(9, -1))).size)
    }

    @Test
    fun durationIgnoresUnknownValuesAndSumsMillisecondsBeforeFormatting() {
        assertNull(emptyList<SongListRow>().totalDuration())
        assertNull(listOf(track(1, duration = -1)).totalDuration())
        assertEquals("1:00", listOf(track(1, duration = 59999), track(2, duration = 1)).totalDuration())
        assertEquals("1:01:02", listOf(track(1, duration = 3662000), track(2, duration = -1)).totalDuration())
        assertEquals("1193:02:47", List(2) { track(it.toLong(), duration = Int.MAX_VALUE) }.totalDuration())
    }

    private fun track(id: Long, disc: Int? = null, duration: Int = 0) = SongListRow(
        id = id, folderId = 1, mediaId = id, source = "MEDIA_STORE", uri = "content://media/external/audio/media/$id",
        filePath = "/Music/$id.flac", fileName = "$id.flac", fileSize = 0, fileExtension = "flac",
        title = "Track", artist = null, albumArtist = null, album = null,
        discNumber = disc, trackerNumber = null, genre = null, date = null,
        durationMilliseconds = duration, bitrate = 0, sampleRate = 0, channels = 0,
        fileLastModified = 0, fileAdded = 0, titleGroupKey = "#", artistGroupKey = "#", albumGroupKey = "#",
    )
}
