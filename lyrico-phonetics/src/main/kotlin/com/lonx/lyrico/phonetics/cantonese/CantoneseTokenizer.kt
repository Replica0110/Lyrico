package com.lonx.lyrico.phonetics.cantonese

import com.lonx.lyrico.phonetics.ReadingToken
import com.lonx.lyrico.phonetics.dictionary.LpdDictionary
import com.lonx.lyrico.phonetics.text.CharacterKind
import com.lonx.lyrico.phonetics.text.EncodedText
import com.lonx.lyrico.phonetics.text.ReadingOverride
import com.lonx.lyrico.phonetics.text.Tokenizer
import com.lonx.lyrico.phonetics.text.characterKind

internal class CantoneseTokenizer(private val dictionary: LpdDictionary) : Tokenizer {
    override fun tokenize(input: EncodedText, overrides: List<ReadingOverride>): List<ReadingToken> {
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
            val syllables = reading?.jyutpingSyllables()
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
}
