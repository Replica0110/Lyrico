package com.lonx.lyrico.domain.lyrics.document

internal object TtmlTime {
    private val milliseconds = Regex("""^(\d+(?:\.\d+)?)ms$""")
    private val seconds = Regex("""^(\d+(?:\.\d+)?)s$""")
    private val plainSeconds = Regex("""^(\d+(?:\.\d+)?)$""")
    private val clockHours = Regex("""^(\d+):(\d{2}):(\d{2})(?:\.(\d+))?$""")
    private val clockMinutes = Regex("""^(\d+):(\d{2})(?:\.(\d+))?$""")

    fun parseMsOrNull(value: String?): Long? {
        val text = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        // The writer emits this form twice per timed syllable. Avoid allocating regex matches.
        if (text.length == 12 && text[2] == ':' && text[5] == ':' && text[8] == '.') {
            val hours = text.twoDigits(0)
            val minutes = text.twoDigits(3)
            val seconds = text.twoDigits(6)
            val centiseconds = text.twoDigits(9)
            val last = text[11] - '0'
            if (hours >= 0 && minutes >= 0 && seconds >= 0 && centiseconds >= 0 && last in 0..9) {
                return ((hours * 60L + minutes) * 60 + seconds) * 1000 + centiseconds * 10 + last
            }
        }
        milliseconds.matchEntire(text)?.let { match ->
            return match.groupValues[1].toFiniteDoubleOrNull()?.toLong()
        }
        seconds.matchEntire(text)?.let { match ->
            return match.groupValues[1].toFiniteDoubleOrNull()?.times(1000)?.toLong()
        }
        plainSeconds.matchEntire(text)?.let { match ->
            return match.groupValues[1].toFiniteDoubleOrNull()?.times(1000)?.toLong()
        }
        clockHours.matchEntire(text)?.let { match ->
            return clockMs(
                hours = match.groupValues[1],
                minutes = match.groupValues[2],
                seconds = match.groupValues[3],
                fraction = match.groupValues[4]
            )
        }
        clockMinutes.matchEntire(text)?.let { match ->
            return clockMs(
                hours = "0",
                minutes = match.groupValues[1],
                seconds = match.groupValues[2],
                fraction = match.groupValues[3]
            )
        }
        return null
    }

    fun isValid(value: String?): Boolean = parseMsOrNull(value) != null

    private fun String.twoDigits(index: Int): Int {
        val tens = this[index] - '0'
        val ones = this[index + 1] - '0'
        return if (tens in 0..9 && ones in 0..9) tens * 10 + ones else -1
    }

    private fun clockMs(hours: String, minutes: String, seconds: String, fraction: String): Long? {
        return runCatching {
            val wholeSeconds = Math.addExact(
                Math.addExact(
                    Math.multiplyExact(hours.toLong(), 3600L),
                    Math.multiplyExact(minutes.toLong(), 60L)
                ),
                seconds.toLong()
            )
            val milliseconds = fraction.takeIf { it.isNotEmpty() }
                ?.padEnd(3, '0')
                ?.take(3)
                ?.toLong()
                ?: 0L
            Math.addExact(Math.multiplyExact(wholeSeconds, 1000L), milliseconds)
        }.getOrNull()
    }

    private fun String.toFiniteDoubleOrNull(): Double? {
        return toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}
