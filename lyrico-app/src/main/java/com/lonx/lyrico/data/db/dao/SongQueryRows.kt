package com.lonx.lyrico.data.db.dao

import androidx.room.Embedded

/** 列表、歌曲详情和文件操作共用的只读数据。排序仍由 SQLite 完成。 */
data class SongListRow(
    val id: Long,
    val folderId: Long,
    val mediaId: Long,
    val source: String,
    val uri: String,
    val filePath: String,
    val fileName: String,
    val fileSize: Long,
    val fileExtension: String?,
    val title: String?,
    val artist: String?,
    val albumArtist: String?,
    val album: String?,
    val discNumber: Int?,
    val trackerNumber: String?,
    val genre: String?,
    val date: String?,
    val durationMilliseconds: Int,
    val bitrate: Int,
    val sampleRate: Int,
    val channels: Int,
    val fileLastModified: Long,
    val fileAdded: Long,
    val titleGroupKey: String,
    val artistGroupKey: String,
    val albumGroupKey: String
)

internal const val SONG_LIST_COLUMNS = """
    s.id, s.folderId, s.mediaId, s.source, s.uri, s.filePath, s.fileName, s.fileSize, s.fileExtension,
    s.title, s.artist, s.albumArtist, s.album, s.discNumber, s.trackerNumber, s.genre, s.date,
    s.durationMilliseconds, s.bitrate, s.sampleRate, s.channels, s.fileLastModified, s.fileAdded,
    s.titleGroupKey, s.artistGroupKey, s.albumGroupKey
"""

/** 字段筛选、本地搜索和批量编辑额外需要的标签，歌词正文单独查询。 */
data class SongMetadataRow(
    @Embedded val song: SongListRow,
    val composer: String?,
    val lyricist: String?,
    val comment: String?,
    val language: String?,
    val copyright: String?,
    val rating: Int?,
    val replayGainTrackGain: String?,
    val replayGainTrackPeak: String?,
    val replayGainAlbumGain: String?,
    val replayGainAlbumPeak: String?,
    val replayGainReferenceLoudness: String?,
    val hasLyrics: Boolean,
    val dbUpdateTime: Long
)

internal const val SONG_TAG_COLUMNS = """
    $SONG_LIST_COLUMNS,
    s.composer, s.lyricist, s.comment, s.language, s.copyright, s.rating, s.replayGainTrackGain,
    s.replayGainTrackPeak, s.replayGainAlbumGain, s.replayGainAlbumPeak, s.replayGainReferenceLoudness,
    EXISTS(SELECT 1 FROM song_lyrics WHERE songId = s.id AND lyrics IS NOT NULL) AS hasLyrics,
    s.dbUpdateTime
"""

/** 批量任务记录所需的文件标识和路径。 */
data class SongFileRow(
    val mediaId: Long,
    val uri: String,
    val filePath: String,
    val fileName: String
)
