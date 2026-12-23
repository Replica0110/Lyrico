package com.lonx.lyrico.data.song.search

import com.lonx.lyrico.data.db.dao.SongLyricsForFts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricFtsIndexerTest {
    @Test
    fun `explicit empty search text does not resurrect raw lyrics`() {
        val document = LyricFtsIndexer.prepare(SongLyricsForFts(1, "song", "原文", ""))
        assertTrue(document.lines.isEmpty())
        assertEquals("", document.text)
    }

    @Test
    fun `null search text falls back to lyrics and indexes CJK characters separately`() {
        val document = LyricFtsIndexer.prepare(SongLyricsForFts(1, "song", "[00:01.00]原文", null))
        assertEquals(listOf("原文"), document.lines)
        assertEquals(listOf("原 文"), document.tokens)
    }

    @Test
    fun `precomputed and extracted lines are combined without duplicate rows`() {
        val document = LyricFtsIndexer.prepare(
            SongLyricsForFts(1, "song", "[00:01.00]原文\n[00:02.00]另一句", "原文\n预计算")
        )
        assertEquals(listOf("原文", "预计算", "另一句"), document.lines)
        assertEquals("原文\n预计算\n另一句", document.text)
    }
}
