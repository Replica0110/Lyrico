package com.lonx.lyrico.worker.processor

import com.lonx.lyrico.data.song.search.SearchSource
import com.lonx.lyrico.data.song.search.SongSearchResult

internal data class ScoredSearchResult(
    val result: SongSearchResult,
    val score: Double,
    val source: SearchSource? = null
)
