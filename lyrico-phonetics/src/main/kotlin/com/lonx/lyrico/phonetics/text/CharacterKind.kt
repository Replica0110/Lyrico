package com.lonx.lyrico.phonetics.text

internal enum class CharacterKind {
    DEFAULT, KANJI, HIRAGANA, KATAKANA, ALPHA, NUMERIC, SYMBOL, SPACE
}

internal fun characterKind(codePoint: Int): CharacterKind = when {
    Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint) -> CharacterKind.SPACE
    Character.isDigit(codePoint) -> CharacterKind.NUMERIC
    codePoint == 'ー'.code || codePoint in 0xff66..0xff9f -> CharacterKind.KATAKANA
    else -> when (Character.UnicodeScript.of(codePoint)) {
        Character.UnicodeScript.HAN -> CharacterKind.KANJI
        Character.UnicodeScript.HIRAGANA -> CharacterKind.HIRAGANA
        Character.UnicodeScript.KATAKANA -> CharacterKind.KATAKANA
        Character.UnicodeScript.LATIN -> CharacterKind.ALPHA
        else -> if (Character.isLetter(codePoint)) CharacterKind.DEFAULT else CharacterKind.SYMBOL
    }
}
