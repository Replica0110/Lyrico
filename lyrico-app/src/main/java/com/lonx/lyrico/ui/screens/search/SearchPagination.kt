package com.lonx.lyrico.ui.screens.search

import com.lonx.lyrico.data.song.search.SongSearchResult

internal data class SearchPageMergeResult<T>(
    val results: List<T>,
    val addedCount: Int,
    val hasMore: Boolean
)

internal fun mergeSearchPage(
    existing: List<SongSearchResult>,
    incoming: List<SongSearchResult>,
    sourceMayHaveMore: Boolean
) = mergeSearchPage(existing, incoming, sourceMayHaveMore, SongSearchResult::resultKey)

internal inline fun <T> mergeSearchPage(
    existing: List<T>,
    incoming: List<T>,
    sourceMayHaveMore: Boolean,
    resultKey: (T) -> String
): SearchPageMergeResult<T> {
    val seenKeys = existing.mapTo(mutableSetOf(), resultKey)
    val uniqueIncoming = incoming.filter { seenKeys.add(resultKey(it)) }

    return SearchPageMergeResult(
        results = existing + uniqueIncoming,
        addedCount = uniqueIncoming.size,
        hasMore = sourceMayHaveMore && (existing.isEmpty() || uniqueIncoming.isNotEmpty())
    )
}
