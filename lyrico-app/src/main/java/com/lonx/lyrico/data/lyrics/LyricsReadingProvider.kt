package com.lonx.lyrico.data.lyrics

import com.lonx.lyrico.phonetics.PhoneticEngine
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.ReadingToken

fun interface LyricsReadingProvider {
    fun annotate(language: PhoneticLanguage, text: String, overrides: Map<String, String>): List<ReadingToken>
}

internal object BuiltInReadings : LyricsReadingProvider {
    override fun annotate(language: PhoneticLanguage, text: String, overrides: Map<String, String>) =
        PhoneticEngine.bundled(language).annotate(text, overrides)
}
