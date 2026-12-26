package com.lonx.lyrico.domain.lyrics.document

import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.JapaneseReading
import com.lonx.lyrico.data.lyrics.document.ExtensionMap
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentLine
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentWord
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.ReadingToken
import com.lonx.lyrico.phonetics.cantonese.withoutTones
import com.lonx.lyrico.phonetics.japanese.toHiragana
import com.lonx.lyrico.phonetics.japanese.toKatakana
import com.lonx.lyrico.phonetics.japanese.toRomaji

// The generated text already includes its separators. This hint stays in memory only.
internal const val EXPLICIT_READING_SPACING = "explicitReadingSpacing"

internal fun LyricsDocumentLine.annotationLine(
    tokens: List<ReadingToken>,
    language: PhoneticLanguage,
    options: AnnotationOptions,
    timed: Boolean
): LyricsDocumentLine {
    val spaced = language == PhoneticLanguage.CANTONESE || options.japanese == JapaneseReading.ROMAJI
    val result = StringBuilder()
    val spans = if (timed && words.any { it.startMs != null }) words else emptyList()
    val mapped = mutableListOf<LyricsDocumentWord>()
    var sourceIndex = 0
    var sourceOffset = 0
    var lastTimedIndex = -1
    var groupStart = 0
    var previousKnown = false
    for (token in tokens) {
        val text = token.render(language, options)
        if (spaced && (previousKnown || token.reading != null) &&
            result.lastOrNull()?.isLetterOrDigit() == true && text.firstOrNull()?.isLetterOrDigit() == true
        ) {
            result.append(' ')
        }

        // Sweep both sequences once. If two tokens share a timed source word, render them
        // as a single unit instead of inventing another timestamp within that word.
        var first = -1
        var last = -1
        while (sourceIndex < spans.size && sourceOffset < token.endExclusive) {
            val word = spans[sourceIndex]
            if (word.startMs != null && word.text.isNotEmpty()) {
                if (first < 0) first = sourceIndex
                last = sourceIndex
            }
            if (sourceOffset + word.text.length > token.endExclusive) break
            sourceOffset += word.text.length
            sourceIndex++
        }
        if (first >= 0) {
            if (first != lastTimedIndex) {
                if (mapped.isNotEmpty()) {
                    mapped[mapped.lastIndex] = mapped.last().copy(text = result.substring(groupStart))
                    groupStart = result.length
                }
                mapped.add(LyricsDocumentWord(startMs = spans[first].startMs, endMs = spans[last].endMs, text = ""))
            } else {
                mapped[mapped.lastIndex] = mapped.last().copy(endMs = spans[last].endMs)
            }
            lastTimedIndex = last
        }
        result.append(text)
        previousKnown = token.reading != null
    }
    if (mapped.isNotEmpty()) mapped[mapped.lastIndex] = mapped.last().copy(text = result.substring(groupStart))
    return LyricsDocumentLine(
        startMs = startMs,
        endMs = endMs,
        text = result.toString(),
        words = mapped,
        linkKey = linkKey,
        agentId = agentId,
        extensions = ExtensionMap(values = mapOf(EXPLICIT_READING_SPACING to "true"))
    )
}

private fun ReadingToken.render(language: PhoneticLanguage, options: AnnotationOptions): String {
    if (language == PhoneticLanguage.CANTONESE) {
        val value = reading ?: return surface
        return if (options.tones) value else withoutTones(value)
    }
    val kana = reading ?: surface
    return when (options.japanese) {
        JapaneseReading.ROMAJI -> if (reading == null) toRomaji(surface) else toRomaji()
        JapaneseReading.HIRAGANA -> toHiragana(kana)
        JapaneseReading.KATAKANA -> toKatakana(kana)
    }
}
