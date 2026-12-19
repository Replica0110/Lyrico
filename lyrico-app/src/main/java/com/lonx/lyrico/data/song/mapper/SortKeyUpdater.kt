package com.lonx.lyrico.data.song.mapper

import com.lonx.lyrico.data.db.entity.SongEntity

class SortKeyUpdater {
    fun titleKeys(title: String?, fileName: String): SortKeyUtils.SortKeys =
        SortKeyUtils.getSortKeys(title?.takeIf { it.isNotBlank() } ?: fileName)

    fun update(song: SongEntity): SongEntity {
        val artistText = song.artist?.takeIf { it.isNotBlank() } ?: "未知艺术家"
        val albumText = song.album.orEmpty() + song.albumArtist.orEmpty()

        val titleKeys = titleKeys(song.title, song.fileName)
        val artistKeys = SortKeyUtils.getSortKeys(artistText)
        val albumKeys = SortKeyUtils.getSortKeys(albumText)

        return song.copy(
            titleGroupKey = titleKeys.groupKey,
            titleSortKey = titleKeys.sortKey,
            artistGroupKey = artistKeys.groupKey,
            artistSortKey = artistKeys.sortKey,
            albumGroupKey = albumKeys.groupKey,
            albumSortKey = albumKeys.sortKey,
            dbUpdateTime = System.currentTimeMillis()
        )
    }
}
