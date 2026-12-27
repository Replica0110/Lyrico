package com.lonx.lyrico.data.song.search

import android.os.Parcelable
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.metadata.StandardPluginField
import kotlinx.parcelize.Parcelize

@Parcelize
data class LyricsSearchResult(
    val title: String?,
    val artist: String?,
    val album: String?,
    val lyrics: String?,
    val date: String?,
    val trackerNumber: String?,
    val picUrl: String?,
    val pluginId: String = "",
    val pluginName: String = "",
    val applyTargets: Set<MetadataFieldTarget> = emptySet(),
    val fields: Map<String, String> = emptyMap()
) : Parcelable {
    fun normalizedFields(): Map<String, String> {
        return buildMap {
            // 插件内联歌词仅供预览输入，回填只使用用户确认过的预览文本。
            putAll(fields.sanitizeStandardFields() - StandardPluginField.LYRICS.key)
            lyrics?.takeIf { it.isNotBlank() }?.let { put(StandardPluginField.LYRICS.key, it) }

            title?.takeIf { it.isNotBlank() }?.let { putIfAbsent("title", it) }
            artist?.takeIf { it.isNotBlank() }?.let { putIfAbsent("artist", it) }
            album?.takeIf { it.isNotBlank() }?.let { putIfAbsent("album", it) }
            date?.takeIf { it.isNotBlank() }?.let { putIfAbsent("date", it) }
            trackerNumber?.takeIf { it.isNotBlank() }?.let { putIfAbsent("track_number", it) }
            picUrl?.takeIf { it.isNotBlank() }?.let { putIfAbsent("cover_url", it) }
        }
    }
}
