package com.lonx.lyrico.domain.metadata

import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.metadata.MetadataFieldTarget

/**
 * 库内歌曲记录是否**没有**某个字段的值。
 *
 * 与 `SearchResultApplier` 对 `AudioTagData` 的判空语义一致，只是数据来源不同；新增字段时两边都要补。
 * 封面与自定义标签需要单独的数据源，不能用数据库列假定其存在。
 */
fun SongMetadataRow.isTargetBlank(target: MetadataFieldTarget): Boolean = when (target) {
    MetadataFieldTarget.TITLE -> song.title.isNullOrBlank()
    MetadataFieldTarget.ARTIST -> song.artist.isNullOrBlank()
    MetadataFieldTarget.ALBUM -> song.album.isNullOrBlank()
    MetadataFieldTarget.ALBUM_ARTIST -> song.albumArtist.isNullOrBlank()
    MetadataFieldTarget.GENRE -> song.genre.isNullOrBlank()
    MetadataFieldTarget.DATE -> song.date.isNullOrBlank()
    MetadataFieldTarget.TRACK_NUMBER -> song.trackerNumber.isNullOrBlank()
    MetadataFieldTarget.DISC_NUMBER -> song.discNumber == null
    MetadataFieldTarget.COMPOSER -> composer.isNullOrBlank()
    MetadataFieldTarget.LYRICIST -> lyricist.isNullOrBlank()
    MetadataFieldTarget.COMMENT -> comment.isNullOrBlank()
    MetadataFieldTarget.LANGUAGE -> language.isNullOrBlank()
    MetadataFieldTarget.COPYRIGHT -> copyright.isNullOrBlank()
    MetadataFieldTarget.RATING -> rating == null
    MetadataFieldTarget.REPLAY_GAIN_TRACK_GAIN -> replayGainTrackGain.isNullOrBlank()
    MetadataFieldTarget.REPLAY_GAIN_TRACK_PEAK -> replayGainTrackPeak.isNullOrBlank()
    MetadataFieldTarget.REPLAY_GAIN_ALBUM_GAIN -> replayGainAlbumGain.isNullOrBlank()
    MetadataFieldTarget.REPLAY_GAIN_ALBUM_PEAK -> replayGainAlbumPeak.isNullOrBlank()
    MetadataFieldTarget.REPLAY_GAIN_REFERENCE_LOUDNESS -> replayGainReferenceLoudness.isNullOrBlank()
    // 歌词需要判断空白正文，封面和自定义标签也各有独立查询。
    MetadataFieldTarget.LYRICS, MetadataFieldTarget.COVER, MetadataFieldTarget.CUSTOM ->
        error("$target requires a dedicated lookup")
}
