package com.lonx.lyrico.ui.screens.search

import com.lonx.lyrico.data.song.search.SongSearchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SearchPaginationTest {
    @Test
    fun deduplicatesBySourceAndSongAcrossPagesEvenWhenDisplayFieldsChange() {
        val first = SongSearchResult(id = "23", pluginId = "a1", pluginName = "A")
        val sameId = first.copy(pluginId = "b", pluginName = "B")
        val other = first.copy(pluginId = "a", id = "123")
        val page = mergeSearchPage(
            existing = listOf(first),
            incoming = listOf(first.copy(title = "Updated"), sameId, other, other.copy(album = "Updated")),
            sourceMayHaveMore = true,
        )
        assertEquals(listOf(first, sameId, other), page.results)
        assertEquals(2, page.addedCount)
        val repeated = mergeSearchPage(page.results, listOf(sameId.copy(artist = "Updated")), sourceMayHaveMore = true)
        assertFalse(repeated.hasMore)
    }
}
