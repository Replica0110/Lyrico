package com.lonx.lyrico.phonetics

import com.lonx.lyrico.phonetics.cantonese.CantoneseTokenizer
import com.lonx.lyrico.phonetics.cantonese.jyutpingSyllables
import com.lonx.lyrico.phonetics.dictionary.LpdDictionary
import com.lonx.lyrico.phonetics.japanese.JapaneseTokenizer
import com.lonx.lyrico.phonetics.text.EncodedText
import com.lonx.lyrico.phonetics.text.ReadingOverride
import com.lonx.lyrico.phonetics.text.Tokenizer

enum class PhoneticLanguage {
    JAPANESE,
    CANTONESE
}

class PhoneticEngine internal constructor(private val dictionary: LpdDictionary) {
    val language: PhoneticLanguage get() = dictionary.language
    val version: String get() = dictionary.version
    val license: String get() = dictionary.license
    val format: String get() = dictionary.format
    val entryCount: Int get() = dictionary.entryCount

    private val tokenizer: Tokenizer = when (language) {
        PhoneticLanguage.JAPANESE -> JapaneseTokenizer(dictionary)
        PhoneticLanguage.CANTONESE -> CantoneseTokenizer(dictionary)
    }

    /** The longest override at the earliest position takes priority over any dictionary entry. */
    fun annotate(text: String, overrides: Map<String, String> = emptyMap()): List<ReadingToken> {
        if (text.isEmpty()) return emptyList()
        val input = EncodedText(text)
        val replacements = input.findOverrides(overrides)
        return tokenizer.tokenize(input, replacements)
    }

    private fun EncodedText.findOverrides(overrides: Map<String, String>): List<ReadingOverride> {
        if (overrides.isEmpty()) return emptyList()
        val byInitial = overrides.entries.filter { (word, reading) ->
            word.isNotBlank() && reading.isNotBlank() &&
                    (language == PhoneticLanguage.JAPANESE ||
                            word.codePointCount(0, word.length) == reading.trim().jyutpingSyllables().size)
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

    companion object {
        private val japaneseEngine by lazy { load("ja", PhoneticLanguage.JAPANESE) }
        private val cantoneseEngine by lazy { load("yue", PhoneticLanguage.CANTONESE) }

        /** Load only the requested language. The dictionary and tokenizer have no per-song state. */
        fun bundled(language: PhoneticLanguage): PhoneticEngine = when (language) {
            PhoneticLanguage.JAPANESE -> japaneseEngine
            PhoneticLanguage.CANTONESE -> cantoneseEngine
        }

        private fun load(name: String, expected: PhoneticLanguage): PhoneticEngine {
            val dictionary = LpdDictionary.bundled(name)
            check(dictionary.language == expected)
            return PhoneticEngine(dictionary)
        }
    }
}
