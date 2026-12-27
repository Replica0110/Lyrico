package com.lonx.lyrico.domain.lyrics.document

import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.JapaneseReading
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentLine
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentRubySyllable
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentWord
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.ReadingToken
import com.lonx.lyrico.phonetics.cantonese.withoutTones
import com.lonx.lyrico.phonetics.japanese.alignKanji
import com.lonx.lyrico.phonetics.japanese.furiganaSegments
import com.lonx.lyrico.phonetics.japanese.romajiSegments
import com.lonx.lyrico.phonetics.japanese.toHiragana
import com.lonx.lyrico.phonetics.japanese.toKatakana
import com.lonx.lyrico.phonetics.japanese.toRomaji
import com.lonx.lyrico.phonetics.japanese.withCounterReading

/** A sung reading belongs to this occurrence, not every occurrence of the same word. */
internal fun LyricsDocumentLine.preferRuby(
    tokens: List<ReadingToken>,
    language: PhoneticLanguage,
    songOverrides: Map<String, String>
): List<ReadingToken> {
    if (words.none { it.ruby.isNotEmpty() }) return tokens
    val result = tokens.toMutableList()
    val japanese = language == PhoneticLanguage.JAPANESE
    var offset = 0
    for (word in words) {
        val wordStart = offset
        offset += word.text.length
        if (word.ruby.isEmpty() || word.text.isBlank()) continue
        // A timed base can include surrounding spaces. Keep their tokens in the reading line.
        val base = if (japanese) word.text.trim() else word.text
        val reading = word.ruby.joinToString(if (japanese) "" else " ") { it.text.trim() }
        val counter = japanese && base == "人"
        if (reading.isBlank() || (japanese && !counter && !reading.any(::isKana))) continue
        val start = wordStart + word.text.indexOf(base)
        val end = start + base.length
        val first = result.indexOfFirst { it.endExclusive > start }
        val last = result.indexOfLast { it.start < end }
        if (first < 0 || last < first) continue
        if ((first..last).any { (result[it].overrideWord ?: result[it].surface) in songOverrides }) continue
        val left = result[first]
        if (counter && first == last) {
            val adjusted = left.withCounterReading(reading)
            if (adjusted != null) {
                result[first] = adjusted
                continue
            }
            if (!reading.any(::isKana)) continue
        }
        val right = result[last]
        val prefix = left.surface.take(start - left.start)
        val suffix = right.surface.drop(end - right.start)
        val kanaEdges = japanese && prefix.all(::isKana) && suffix.all(::isKana)
        // A matching partial annotation must not erase the reading of the remaining kanji
        // or turn one romaji token into several words when a timed line is filled again.
        if (japanese && first == last && !kanaEdges) {
            val match = left.alignKanji()?.firstOrNull { it.start == start && it.endExclusive == end }
            if (match?.kana == toHiragana(reading)) continue
        }
        result.subList(first, last + 1).clear()
        if (kanaEdges) {
            // Keep 食 + べる together even when only the kanji has ruby.
            result.add(first, ReadingToken(left.start, right.endExclusive,
                prefix + base + suffix, prefix + reading + suffix))
        } else {
            val replacement = buildList {
                if (prefix.isNotEmpty()) add(ReadingToken(left.start, start, prefix, null))
                add(ReadingToken(start, end, base, reading))
                if (suffix.isNotEmpty()) add(ReadingToken(end, right.endExclusive, suffix, null))
            }
            result.addAll(first, replacement)
        }
    }
    return result
}

// Parsed ruby containers also carry the original tts:ruby attribute. It must not
// become an unbound attribute on an ordinary timed span when switching to line output.
internal fun LyricsDocumentLine.withoutRuby() = copy(words = words.map { it.withoutRuby() })

private fun LyricsDocumentWord.withoutRuby() = if (ruby.isEmpty()) this else copy(
    ruby = emptyList(),
    extensions = extensions.copy(attributes = extensions.attributes.filterKeys {
        it.localName != "ruby" || it.namespaceUri != TtmlXmlNames.NS_TTS
    })
)

internal enum class RubyCoverage { ANNOTATED, NO_BASE, NEEDS_LINE }

internal data class RubyAnnotation(val line: LyricsDocumentLine, val coverage: RubyCoverage)

private data class RubyRange(val start: Int, val end: Int, val reading: String)

internal fun LyricsDocumentLine.withRuby(
    tokens: List<ReadingToken>,
    language: PhoneticLanguage,
    options: AnnotationOptions,
    missingReadings: List<ReadingToken>,
    hasReadingLine: Boolean
): RubyAnnotation {
    val japanese = language == PhoneticLanguage.JAPANESE
    val romaji = japanese && options.japanese == JapaneseReading.ROMAJI
    val kana = japanese && !romaji
    val bases = if (options.policy == AnnotationPolicy.REPLACE && words.any { it.ruby.size > 1 }) {
        words.flatMap { it.timedRubyBases() }
    } else words
    val boundaries = if (japanese) bases.timedBoundaries() else emptySet()
    val ranges = tokens.flatMap { token ->
        when {
            !japanese -> token.jyutpingRanges(options.tones)
            romaji -> token.romajiSegments(boundaries).map { RubyRange(it.start, it.endExclusive, it.text) }
            else -> token.furiganaSegments(boundaries).map { RubyRange(it.start, it.endExclusive, it.kana) }
        }
    }
    // Kana spelling can vary between dictionaries even when there is no character
    // to annotate. Only a failed alignment needs a reading line in that case.
    val emptyCoverage = if (kana && ranges.isEmpty()) RubyCoverage.NO_BASE else RubyCoverage.NEEDS_LINE
    if (words.isEmpty()) {
        if (ranges.isEmpty()) return RubyAnnotation(this, emptyCoverage)
        return RubyAnnotation(splitUntimedLine(ranges, kana, options.japanese), RubyCoverage.ANNOTATED)
    }

    val source = visibleText()
    var offset = 0
    var index = 0
    var missingIndex = 0
    var unresolved = false
    val annotated = bases.mapIndexed { baseIndex, original ->
        val start = offset
        offset += original.text.length
        val first = index
        while (index < ranges.size && ranges[index].start < offset) index++
        if (original.ruby.isNotEmpty()) {
            if (options.policy != AnnotationPolicy.REPLACE) return@mapIndexed original
            while (missingIndex < missingReadings.size && missingReadings[missingIndex].endExclusive <= start) {
                missingIndex++
            }
            if (missingIndex < missingReadings.size && missingReadings[missingIndex].start < offset) return@mapIndexed original
        }

        val labels = mutableListOf<String>()
        var cursor = start
        for (i in first until index) {
            val range = ranges[i]
            // A single sound like ちゃ can span two timed kana. Place it once, at its
            // onset, without changing either base's timing or inventing a second vowel.
            if (range.end > offset && !(romaji && source.substring(range.start, range.end).all(::isKanaPart))) {
                unresolved = true
                continue
            }
            if (kana) {
                // Include okurigana only when the same timed base also contains its kanji.
                val gap = source.substring(cursor, range.start).kanaText()
                labels.add((gap + range.reading).rubyText(options.japanese))
            } else {
                labels.add(range.reading)
            }
            cursor = range.end
        }
        if (labels.isEmpty()) {
            // Replacing romaji with furigana removes the old readings on kana. A small
            // kana already covered by a digraph must not keep a second, stale reading.
            val continuation = romaji && first > 0 && ranges[first - 1].end > start
            if ((kana || continuation) && original.text.kanaText().isNotEmpty()) return@mapIndexed original.withoutRuby()
            // The source can already have a timed reading for an indivisible compound.
            if (japanese && original.ruby.any { it.text.any(::isKana) }) {
                return@mapIndexed original.copy(ruby = original.ruby.map { it.copy(text = it.text.rubyText(options.japanese)) })
            }
            return@mapIndexed original
        }
        if (kana && cursor < offset) {
            val tail = source.substring(cursor, offset).kanaText()
            if (tail.isNotEmpty()) labels[labels.lastIndex] += tail.rubyText(options.japanese)
        }
        // AMLL trims each ruby text separately. A shared timestamp needs one text with
        // internal spaces, not whitespace on adjacent text nodes or in the original lyric.
        val label = labels.joinToString(if (kana) "" else " ")
        val end = original.endMs ?: if (original.startMs == null) estimateTime(offset) else {
            bases.subList(baseIndex + 1, bases.size).firstNotNullOfOrNull { it.startMs } ?: ttmlEndMs()
        }
        original.copy(ruby = listOf(LyricsDocumentRubySyllable(original.startMs ?: estimateTime(start), end, label)))
    }
    // Avoid replacing the only useful reading of a compound with just its kana suffix.
    if (unresolved && annotated.none { it.ruby.isNotEmpty() && it.text.hasIdeograph() }) {
        // Switching to furigana still retires old romaji on independent kana bases.
        val line = if (kana && options.policy == AnnotationPolicy.REPLACE) copy(words = annotated) else this
        return RubyAnnotation(line, RubyCoverage.NEEDS_LINE)
    }
    val coverage = when {
        unresolved && hasReadingLine -> RubyCoverage.NEEDS_LINE
        annotated.none { it.ruby.isNotEmpty() } -> emptyCoverage
        else -> RubyCoverage.ANNOTATED
    }
    return RubyAnnotation(copy(words = annotated), coverage)
}

private fun isKanaPart(char: Char) = isKana(char) || char in "ーﾞﾟ\u3099\u309a"

// A timed base can include punctuation and spacing. Keep those in the lyric only.
private fun String.kanaText(): String {
    if (all(::isKanaPart)) return this
    if (indices.any { !isKanaPart(this[it]) && Character.isLetterOrDigit(codePointAt(it)) }) return ""
    return filter(::isKanaPart)
}

private fun List<LyricsDocumentWord>.timedBoundaries(): Set<Int> = buildSet {
    var offset = 0
    for (word in this@timedBoundaries) {
        if (word.startMs != null) add(offset)
        offset += word.text.length
        if (word.endMs != null) add(offset)
    }
}

/**
 * Some TTML stores several independently timed characters under a single base.
 * Reuse those exact times only if there is an unambiguous one-to-one mapping.
 */
internal fun LyricsDocumentWord.timedRubyBases(): List<LyricsDocumentWord> {
    if (ruby.size < 2 || ruby.size != text.codePointCount(0, text.length) ||
        extensions.attributes.keys.any { attribute ->
            when (attribute.localName) {
                "ruby" -> attribute.namespaceUri != TtmlXmlNames.NS_TTS
                "begin", "end" -> !attribute.namespaceUri.isNullOrEmpty()
                else -> true
            }
        } || extensions.elements.isNotEmpty() || extensions.values.isNotEmpty()
    ) return listOf(this)
    var offset = 0
    var previousEnd = Long.MIN_VALUE
    return ruby.map { syllable ->
        val begin = syllable.startMs ?: return listOf(this)
        val end = syllable.endMs ?: return listOf(this)
        if (begin < previousEnd || end < begin) return listOf(this)
        previousEnd = end
        val start = offset
        val code = text.codePointAt(offset)
        if (!Character.isIdeographic(code) && code != '々'.code) return listOf(this)
        offset += Character.charCount(code)
        LyricsDocumentWord(begin, end, text.substring(start, offset), listOf(syllable))
    }
}

internal fun String.hasIdeograph() = indices.any { Character.isIdeographic(codePointAt(it)) }

private fun ReadingToken.jyutpingRanges(tones: Boolean): List<RubyRange> {
    val value = reading?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList()
    if (!surface.hasIdeograph()) return emptyList()
    val label = if (tones) value else withoutTones(value)
    val syllables = label.split(' ').filter { it.isNotEmpty() }
    // The engine normally emits one token per code point. An existing reading or a
    // pronunciation override can still cover a phrase, or several syllables on one base.
    if (syllables.size != surface.codePointCount(0, surface.length)) {
        return listOf(RubyRange(start, endExclusive, label))
    }
    var offset = 0
    return syllables.map { syllable ->
        val from = offset
        offset += Character.charCount(surface.codePointAt(offset))
        RubyRange(start + from, start + offset, syllable)
    }
}

private fun String.rubyText(style: JapaneseReading): String = when (style) {
    JapaneseReading.ROMAJI -> toRomaji(this)
    JapaneseReading.HIRAGANA -> toHiragana(this)
    JapaneseReading.KATAKANA -> toKatakana(this)
}

private fun LyricsDocumentLine.splitUntimedLine(
    ranges: List<RubyRange>,
    kana: Boolean,
    style: JapaneseReading
): LyricsDocumentLine {
    val split = buildList {
        var cursor = 0
        for (range in ranges) {
            if (cursor < range.start) add(LyricsDocumentWord(text = text.substring(cursor, range.start)))
            val label = if (kana) range.reading.rubyText(style) else range.reading
            val syllable = LyricsDocumentRubySyllable(estimateTime(range.start), estimateTime(range.end), label)
            add(LyricsDocumentWord(text = text.substring(range.start, range.end), ruby = listOf(syllable)))
            cursor = range.end
        }
        if (cursor < text.length) add(LyricsDocumentWord(text = text.substring(cursor)))
    }
    return copy(words = split)
}

// TTML ruby syllables require begin/end even when the source is only line-timed.
private fun LyricsDocumentLine.estimateTime(offset: Int): Long {
    val start = startMs ?: 0L
    val end = ttmlEndMs()
    val length = if (words.isEmpty()) text.length else words.sumOf { it.text.length }
    return start + ((end - start).coerceAtLeast(0) * offset.toDouble() / length).toLong()
}
