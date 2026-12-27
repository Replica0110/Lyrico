package com.lonx.lyrico.domain.lyrics.document

import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.data.lyrics.document.LyricsDocument

interface LyricsFormatParser {
    val format: LyricsFormat
    /** 试听与 TTML 注音需要保留原始时间边界，格式转换沿用原有的缺省时间补全规则。 */
    fun parse(raw: String, preserveTiming: Boolean = false): LyricsDocument
}

interface LyricsFormatWriter {
    val format: LyricsFormat
    fun write(
        document: LyricsDocument,
        lineOrder: List<LyricsLineTrack> = com.lonx.lyrico.data.lyrics.defaultLyricsLineOrder,
        removeEmptyLines: Boolean = false
    ): String
}
