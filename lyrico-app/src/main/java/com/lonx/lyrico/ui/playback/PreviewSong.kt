package com.lonx.lyrico.ui.playback

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.net.toUri
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.data.db.dao.SongListRow

internal data class PreviewSong(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val cover: Any?,
    // null 从音乐库读取，空字符串表示编辑页主动清空了歌词。
    val draftLyrics: String? = null,
)

internal fun SongListRow.toPreviewSong() = PreviewSong(
    uri = uri,
    title = title?.takeIf { it.isNotBlank() } ?: fileName.substringBeforeLast('.'),
    artist = artist.orEmpty(),
    album = album.orEmpty(),
    durationMs = durationMilliseconds.toLong(),
    cover = CoverRequest(uri.toUri(), fileLastModified),
)

internal val LocalPlayMusic = staticCompositionLocalOf<(PreviewSong) -> Unit> {
    { error("Missing MusicPreviewHost") }
}
