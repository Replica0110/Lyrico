package com.lonx.lyrico.data.lyrics

import com.lonx.lyrico.domain.lyrics.LyricsParser

/** 导入和导出只去掉最后一个扩展名，保留文件名中的其他点号。 */
object LyricsFileNames {
    private const val LRC = "lrc"
    private const val TTML = "ttml"

    fun defaultName(baseName: String?, lyrics: String?): String? {
        if (lyrics.isNullOrBlank()) return null
        val extension = if (LyricsParser.detectFormat(lyrics) == LyricsFormat.TTML) TTML else LRC
        return "${baseName.orEmpty()}.$extension"
    }

    internal fun audioBaseName(fileName: String): String = fileName.substringBeforeLast('.')

    internal fun importBaseName(fileName: String): String? =
        when (fileName.substringAfterLast('.', "").lowercase()) {
            LRC, TTML -> fileName.substringBeforeLast('.').takeIf { it.isNotBlank() }
            else -> null
        }
}
