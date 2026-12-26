package com.lonx.lyrico.phonetics.text

import com.lonx.lyrico.phonetics.ReadingToken

internal data class ReadingOverride(val start: Int, val end: Int, val reading: String)

internal interface Tokenizer {
    fun tokenize(input: EncodedText, overrides: List<ReadingOverride>): List<ReadingToken>
}
