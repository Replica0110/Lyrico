package com.lonx.lyrico.phonetics

private val kana = Regex("[ぁ-ゖァ-ヺー]+")
private val jyutping = Regex("[a-z]+[1-6]")
private val spaces = Regex("\\s+")

/** 用户读音只接受假名或每字一个带调粤拼音节，词典条目沿用各自的格式。 */
fun normalizeReading(language: PhoneticLanguage, word: String, input: String): String? {
    if (word.isBlank()) return null
    return when (language) {
        PhoneticLanguage.JAPANESE -> input.trim().takeIf(kana::matches)
        PhoneticLanguage.CANTONESE -> {
            val syllables = input.trim().lowercase().split(spaces)
            if (syllables.size != word.codePointCount(0, word.length) || !syllables.all(jyutping::matches)) return null
            syllables.joinToString(" ")
        }
    }
}

fun normalizeReadingOverrides(language: PhoneticLanguage, entries: Map<String, String>): Map<String, String> {
    if (entries.isEmpty()) return emptyMap()
    return buildMap {
        for ((word, input) in entries) {
            val surface = word.trim()
            val reading = normalizeReading(language, surface, input) ?: continue
            put(surface, reading)
        }
    }
}
