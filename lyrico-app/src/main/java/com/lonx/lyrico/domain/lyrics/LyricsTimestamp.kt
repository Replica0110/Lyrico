package com.lonx.lyrico.domain.lyrics

import android.annotation.SuppressLint

/** 歌词时间戳的识别、格式化与非负偏移。 */
object LyricsTimestamp {

    // 匹配 LRC/Enhanced LRC 格式: [01:23.456] 或 <01:23.45>
    val lrcTimePattern = Regex("([<\\[])(\\d{2,}):(\\d{2})\\.(\\d{2,3})([>\\]])")

    /**
     * True for a line that is sung at several times, such as [00:12.00][01:15.00]副歌.
     * There is no text between the timestamps, so they time the whole line and not its words.
     */
    fun isRepeatedLine(line: String, matches: List<MatchResult>): Boolean =
        matches.size > 1 && matches.all { it.value.startsWith("[") } &&
                matches.zipWithNext().all { (current, next) ->
                    line.substring(current.range.last + 1, next.range.first).isBlank()
                }

    /**
     * LRC 格式时间戳 (格式: mm:ss.SSS)
     */
    @SuppressLint("DefaultLocale")
    fun formatLrc(millis: Long): String {
        val safeMillis = millis.coerceAtLeast(0L)
        val totalSeconds = safeMillis / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val ms = safeMillis % 1000
        return String.format("%02d:%02d.%03d", minutes, seconds, ms)
    }

    /**
     * TTML 专属时间戳 (格式: HH:mm:ss.SSS)
     */
    fun formatTtml(millis: Long): String {
        val safeMillis = millis.coerceAtLeast(0L)
        val totalSeconds = safeMillis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val ms = safeMillis % 1000
        return buildString(12) {
            if (hours < 10) append('0')
            append(hours).append(':')
            if (minutes < 10) append('0')
            append(minutes).append(':')
            if (seconds < 10) append('0')
            append(seconds).append('.')
            if (ms < 100) append('0')
            if (ms < 10) append('0')
            append(ms)
        }
    }

    /**
     * 计算应用偏移量，保证结果大于等于 0
     */
    fun shift(time: Long, offset: Long): Long {
        return try { Math.addExact(time, offset).coerceAtLeast(0L) }
        catch (_: ArithmeticException) { if (offset > 0) Long.MAX_VALUE else 0L }
    }
}
