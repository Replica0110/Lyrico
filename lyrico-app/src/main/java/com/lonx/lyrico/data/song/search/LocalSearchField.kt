package com.lonx.lyrico.data.song.search

import androidx.annotation.StringRes
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.metadata.MetadataFieldTarget

/** Text-searchable built-in metadata fields shown as dedicated local-search tabs. */
enum class LocalSearchField(
    val target: MetadataFieldTarget,
    private val value: (SongMetadataRow) -> String?
) {
    TITLE(MetadataFieldTarget.TITLE, { it.song.title }),
    ARTIST(MetadataFieldTarget.ARTIST, { it.song.artist }),
    ALBUM(MetadataFieldTarget.ALBUM, { it.song.album }),
    ALBUM_ARTIST(MetadataFieldTarget.ALBUM_ARTIST, { it.song.albumArtist }),
    DATE(MetadataFieldTarget.DATE, { it.song.date }),
    LANGUAGE(MetadataFieldTarget.LANGUAGE, SongMetadataRow::language),
    GENRE(MetadataFieldTarget.GENRE, { it.song.genre }),
    LYRICIST(MetadataFieldTarget.LYRICIST, SongMetadataRow::lyricist),
    COMPOSER(MetadataFieldTarget.COMPOSER, SongMetadataRow::composer),
    COPYRIGHT(MetadataFieldTarget.COPYRIGHT, SongMetadataRow::copyright),
    COMMENT(MetadataFieldTarget.COMMENT, SongMetadataRow::comment);

    @get:StringRes
    val labelRes: Int
        get() = target.labelRes

    fun valueOf(song: SongMetadataRow): String? = value(song)?.takeIf { it.isNotBlank() }

    fun matches(song: SongMetadataRow, query: String): Boolean {
        if (query.isBlank()) return false
        return valueOf(song)?.contains(query, ignoreCase = true) == true
    }
}
