package com.lonx.lyrico.data.song.library

import androidx.annotation.StringRes
import com.lonx.lyrico.R


enum class SortOrder(@param:StringRes val labelRes: Int) {
    ASC(R.string.sort_ascending),
    DESC(R.string.sort_descending)
}

enum class SongSortBy(
    @field:StringRes val labelRes: Int,
    val supportsIndex: Boolean
) {
    TITLE(R.string.label_title, true),
    ARTISTS(R.string.label_artists, true),
    ALBUM(R.string.label_album, true),
    DATE_MODIFIED(R.string.label_date_modified, false),
    DATE_ADDED(R.string.label_date_added, false),
    FILE_SIZE(R.string.label_file_size, false),
    DURATION(R.string.label_duration, false),
    EXTENSION(R.string.label_extension, false),
}

data class SongSortInfo(
    val sortBy: SongSortBy = SongSortBy.TITLE,
    val order: SortOrder = SortOrder.ASC
)

enum class ArtistSortBy(
    @param:StringRes val labelRes: Int,
    val supportsIndex: Boolean
) {
    NAME(R.string.label_name, true),
    SONG_COUNT(R.string.label_song_count, false),
    ALBUM_COUNT(R.string.label_album_count, false)
}

data class ArtistSortInfo(
    val sortBy: ArtistSortBy = ArtistSortBy.NAME,
    val order: SortOrder = SortOrder.ASC
)

enum class AlbumSortBy(
    @param:StringRes val labelRes: Int,
    val supportsIndex: Boolean
) {
    NAME(R.string.label_album, true),
    ALBUM_ARTIST(R.string.label_album_artist, false),
    SONG_COUNT(R.string.label_song_count, false),
    YEAR(R.string.label_year, false)
}

data class AlbumSortInfo(
    val sortBy: AlbumSortBy = AlbumSortBy.NAME,
    val order: SortOrder = SortOrder.ASC
)

// 排序和网格显示共用同一年份，日期标签可能带有月日。
internal fun String?.sortableAlbumYear(): Int? {
    val date = this?.trim() ?: return null
    if (date.length < 4 || date.take(4).any { it !in '0'..'9' }) return null
    if (date.length > 4 && date[4] !in "-/.") return null
    return date.take(4).toIntOrNull()?.takeIf { it > 0 }
}
