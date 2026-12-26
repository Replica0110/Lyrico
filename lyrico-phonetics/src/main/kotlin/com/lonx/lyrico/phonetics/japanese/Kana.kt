package com.lonx.lyrico.phonetics.japanese

import java.text.Normalizer

// Do not fold full-width Latin text, numbers or symbols in the source lyric.
private val kanaClusters = Regex("[ぁ-ゖァ-ヺｦ-ﾟ\u3099\u309a]+")

fun toHiragana(text: String): String = normalizeKana(text) { char ->
    if (char in 'ァ'..'ヶ' || char == 'ヽ' || char == 'ヾ') char - 0x60 else char
}

fun toKatakana(text: String): String = normalizeKana(text) { char ->
    if (char in 'ぁ'..'ゖ' || char == 'ゝ' || char == 'ゞ') char + 0x60 else char
}

private fun normalizeKana(text: String, transform: (Char) -> Char): String {
    val normalized = if (text.any { it in 'ｦ'..'ﾟ' || it == '\u3099' || it == '\u309a' }) {
        kanaClusters.replace(text) { Normalizer.normalize(it.value, Normalizer.Form.NFKC) }
    } else {
        text
    }
    return buildString(normalized.length) {
        for (char in normalized) append(transform(char))
    }
}
