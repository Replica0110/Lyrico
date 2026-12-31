package com.lonx.lyrico.domain.artist

import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.enabledValues

// 拆分标签后，BOM 可能成为名称首字符，SQLite 绑定 UTF-16 时会消耗它。
// 仅清理分组和匹配用的名称，保留原始标签和名称内部的字符。
internal fun String.trimTagName(): String =
    trim { it.isWhitespace() || it == '\uFEFF' || it == '\uFFFE' }

fun String.normalizedArtistKey(): String {
    return trimTagName()
        .replace(Regex("\\s+"), " ")
        .lowercase()
}

fun ArtistSplitConfig.effectiveSeparators(): List<String> =
    separators.enabledValues()
        .filter { it.isNotBlank() }
        .distinctBy { it.trim() }

fun ArtistSplitConfig.effectiveNoSplitArtistNames(): List<String> =
    noSplitArtists.enabledValues()
        .map { it.trimTagName() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.normalizedArtistKey() }
