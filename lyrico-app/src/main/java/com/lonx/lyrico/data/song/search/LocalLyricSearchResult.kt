package com.lonx.lyrico.data.song.search

import com.lonx.lyrico.data.db.dao.SongListRow

data class LocalLyricSearchResult(
    val song: SongListRow,
    val lyricLine: String
)
