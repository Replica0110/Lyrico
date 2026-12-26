package com.lonx.lyrico.phonetics

import java.io.File

enum class PhoneticLanguage {
    JAPANESE,
    CANTONESE
}

/** A contiguous UTF-16 range of the original line. A null reading means keep [surface]. */
data class ReadingToken(
    val start: Int,
    val endExclusive: Int,
    val surface: String,
    val reading: String?,
    val pronunciation: String? = null,
    /** Original override key when its reading has been split into individual syllables. */
    val overrideWord: String? = null
)

class PhoneticEngine private constructor(private val dictionary: LpdDictionary) {
    val language: PhoneticLanguage get() = dictionary.language
    val version: String get() = dictionary.version
    val license: String get() = dictionary.license
    val format: String get() = dictionary.format
    val entryCount: Int get() = dictionary.entryCount

    private val japanese = if (language == PhoneticLanguage.JAPANESE) JapaneseTokenizer(dictionary) else null

    /** The longest override at the earliest position takes priority over any dictionary entry. */
    fun annotate(text: String, overrides: Map<String, String> = emptyMap()): List<ReadingToken> {
        if (text.isEmpty()) return emptyList()
        val input = EncodedText(text)
        val replacements = input.findOverrides(overrides)
        return japanese?.tokenize(input, replacements) ?: cantonese(input, replacements)
    }

    private fun EncodedText.findOverrides(overrides: Map<String, String>): List<ReadingOverride> {
        if (overrides.isEmpty()) return emptyList()
        val byInitial = overrides.entries.filter { (word, reading) ->
            word.isNotBlank() && reading.isNotBlank() &&
                    (language == PhoneticLanguage.JAPANESE ||
                            word.codePointCount(0, word.length) == reading.trim().split(spaces).size)
        }.sortedByDescending { it.key.length }.groupBy { it.key.first() }
        val matches = mutableListOf<ReadingOverride>()
        var cursor = 0
        while (cursor < text.length) {
            val entry = byInitial[text[cursor]]?.firstOrNull { text.startsWith(it.key, cursor) }
            if (entry == null || entry.key.last().isHighSurrogate()) {
                cursor = advance(cursor)
                continue
            }
            val end = cursor + entry.key.length
            matches.add(ReadingOverride(cursor, end, entry.value.trim()))
            cursor = end
        }
        return matches
    }

    private fun cantonese(input: EncodedText, overrides: List<ReadingOverride>): List<ReadingToken> {
        val text = input.text
        val result = mutableListOf<ReadingToken>()
        var cursor = 0
        var index = 0
        while (cursor < text.length) {
            val next = overrides.getOrNull(index)
            val limit = next?.start ?: text.length
            var end = input.advance(cursor)
            var reading: String? = null
            var overrideWord: String? = null
            if (next != null && cursor == next.start) {
                end = next.end
                reading = next.reading
                overrideWord = text.substring(cursor, end)
                index++
            } else {
                var longestKey = -1
                dictionary.match(input, cursor, limit) { until, key ->
                    end = until
                    longestKey = key
                }
                if (longestKey >= 0) {
                    reading = dictionary.reading(dictionary.firstRecord(longestKey))
                } else {
                    val kind = characterKind(text.codePointAt(cursor))
                    if (kind == CharacterKind.ALPHA || kind == CharacterKind.NUMERIC || kind == CharacterKind.SPACE) {
                        while (end < limit && characterKind(text.codePointAt(end)) == kind) {
                            var known = false
                            dictionary.match(input, end, limit) { _, _ -> known = true }
                            if (known) break
                            end = input.advance(end)
                        }
                    }
                }
            }
            val syllables = reading?.split(spaces)
            if (syllables == null || syllables.size != text.codePointCount(cursor, end)) {
                // Some single characters have multiple syllables, e.g. 卅 → saa1 aa6.
                result.add(ReadingToken(cursor, end, text.substring(cursor, end), reading))
                cursor = end
            } else {
                for (syllable in syllables) {
                    val until = input.advance(cursor)
                    result.add(ReadingToken(cursor, until, text.substring(cursor, until), syllable, overrideWord = overrideWord))
                    cursor = until
                }
            }
        }
        return result
    }

    companion object {
        private val spaces = Regex("\\s+")

        /** Skip verification only when reopening an unchanged file already validated at install. */
        fun open(file: File, verify: Boolean = true): PhoneticEngine =
            PhoneticEngine(LpdDictionary.open(file, verify))
    }
}

internal data class ReadingOverride(val start: Int, val end: Int, val reading: String)
