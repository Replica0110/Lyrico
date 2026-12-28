package com.lonx.lyrico.domain.lyrics

/** 批量编辑先替换歌词，再对替换后的正文偏移。null 保留原文，空串清空。 */
internal class BatchLyricsEdit(
    private val replacement: String?,
    private val offsetMs: Long,
) {
    private val hasReplacementText = replacement?.isNotBlank()

    fun hasOffset(hasOriginalLyrics: Boolean): Boolean =
        offsetMs != 0L && (hasReplacementText ?: hasOriginalLyrics)

    fun beforeOffset(original: String?): String? = replacement ?: original

    fun applyTo(original: String?): String? =
        beforeOffset(original)?.let { LyricsTextTransform.shiftOffset(it, offsetMs) }
}
