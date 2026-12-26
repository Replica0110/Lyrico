package com.lonx.lyrico.phonetics

import java.text.Normalizer

// Do not fold full-width Latin text, numbers or symbols in the source lyric.
private val kanaClusters = Regex("[ぁ-ゖァ-ヺｦ-ﾟ\u3099\u309a]+")
private val toneNumber = Regex("(?<=[a-zA-Z])[1-6](?![0-9])")

fun withoutTones(text: String): String = text.replace(toneNumber, "")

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

private val syllables = buildMap<Char, String> {
    fun row(kana: String, latin: String) {
        val values = latin.split(' ')
        require(kana.length == values.size)
        kana.forEachIndexed { index, char -> put(char, values[index]) }
    }
    row("あいうえお", "a i u e o")
    row("かきくけこ", "ka ki ku ke ko")
    row("がぎぐげご", "ga gi gu ge go")
    row("さしすせそ", "sa shi su se so")
    row("ざじずぜぞ", "za ji zu ze zo")
    row("たちつてと", "ta chi tsu te to")
    row("だぢづでど", "da ji zu de do")
    row("なにぬねの", "na ni nu ne no")
    row("はひふへほ", "ha hi fu he ho")
    row("ばびぶべぼ", "ba bi bu be bo")
    row("ぱぴぷぺぽ", "pa pi pu pe po")
    row("まみむめも", "ma mi mu me mo")
    row("やゆよ", "ya yu yo")
    row("らりるれろ", "ra ri ru re ro")
    row("わゐゑをん", "wa wi we o n")
    row("ぁぃぅぇぉゃゅょゎゔゕゖ", "a i u e o ya yu yo wa vu ka ke")
    row("ヷヸヹヺ", "va vi ve vo")
}

private val digraphs = buildMap {
    val prefixes = "ky gy sh j ch j ny hy by py my ry".split(' ')
    "きぎしじちぢにひびぴみり".forEachIndexed { index, char ->
        put("${char}ゃ", prefixes[index] + "a")
        put("${char}ゅ", prefixes[index] + "u")
        put("${char}ょ", prefixes[index] + "o")
    }
    putAll(
        mapOf(
            "いぇ" to "ye", "うぃ" to "wi", "うぇ" to "we", "うぉ" to "wo",
            "くぁ" to "kwa", "くぃ" to "kwi", "くぇ" to "kwe", "くぉ" to "kwo",
            "ぐぁ" to "gwa", "しぇ" to "she", "じぇ" to "je", "ちぇ" to "che",
            "つぁ" to "tsa", "つぃ" to "tsi", "つぇ" to "tse", "つぉ" to "tso",
            "てぃ" to "ti", "でぃ" to "di", "とぅ" to "tu", "どぅ" to "du",
            "てゅ" to "tyu", "でゅ" to "dyu", "ふぁ" to "fa", "ふぃ" to "fi",
            "ふぇ" to "fe", "ふぉ" to "fo", "ふゅ" to "fyu", "ゔぁ" to "va",
            "ゔぃ" to "vi", "ゔぇ" to "ve", "ゔぉ" to "vo", "ゔゅ" to "vyu"
        )
    )
}

private fun String.digraph(index: Int): String? =
    if (index + 1 < length && this[index + 1] in "ぁぃぅぇぉゃゅょ") digraphs[substring(index, index + 2)] else null

private fun String.syllable(index: Int): String? =
    if (index < length) digraph(index) ?: syllables[this[index]] else null

private val macrons = mapOf('a' to 'ā', 'i' to 'ī', 'u' to 'ū', 'e' to 'ē', 'o' to 'ō')

/** Keep spelling for long vowels (令和 → reiwa), but honor e.g. the particle は pronounced ワ. */
private fun ReadingToken.romajiReading(): String? {
    val kana = reading ?: return null
    val spoken = pronunciation ?: return kana
    val onlyVowelMarks = kana.length == spoken.length && kana.indices.all { index ->
        spoken[index] == kana[index] || spoken[index] == 'ー' && kana[index] in "アイウエオ"
    }
    return if (onlyVowelMarks) kana else spoken
}

fun ReadingToken.toRomaji(): String = romajiReading()?.let(::toRomaji) ?: surface

/** Romanize one kana word. Use [ReadingToken.toRomaji] for dictionary results. */
fun toRomaji(text: String): String = romanize(toHiragana(text))

// When requested, record the output length at each complete kana boundary. A zero
// inside a word means the surrounding kana cannot be separated (e.g. きょう → kyō).
private fun romanize(kana: String, ends: IntArray? = null): String {
    return buildString {
        var index = 0
        var previousVowel: Char? = null
        while (index < kana.length) {
            val char = kana[index]
            val digraph = kana.digraph(index)
            val syllable = digraph ?: syllables[char]
            val vowel = previousVowel
            previousVowel = null
            val prolonged = char == 'ー' || (vowel == 'o' && syllable == "o") ||
                    ((vowel == 'o' || vowel == 'u') && syllable == "u")
            if (vowel != null && prolonged) {
                set(length - 1, macrons.getValue(vowel))
                if (ends != null) ends[index] = 0
            } else if (char == 'っ') {
                val next = kana.syllable(index + 1)
                when {
                    next == null || next.first() in "aeioun" -> {
                        append('\'')
                        if (ends != null) ends[index] = 0
                    }
                    next.startsWith("ch") -> append('t')
                    else -> append(next.first())
                }
            } else if (char == 'ん') {
                val next = kana.syllable(index + 1)
                append(if (next != null && next.first() in "aeiouy") "n'" else "n")
            } else if (syllable == null) {
                append(char)
            } else {
                append(syllable)
                previousVowel = syllable.last().takeIf { it in macrons }
                if (digraph != null) index++
            }
            index++
            if (ends != null) ends[index] = length
        }
    }
}

/** A romanized reading with its absolute UTF-16 range in the original line. */
data class RomajiSegment(val start: Int, val endExclusive: Int, val text: String)

/**
 * Split only where a written character and a complete romanized syllable both end.
 * Romanize the full reading first so 学 in 学校 retains the following k and ん before
 * a vowel keeps its apostrophe. Unknown kanji and unchanged non-kana have no label.
 * [timedBoundaries] contains absolute UTF-16 offsets between separately timed characters.
 */
fun ReadingToken.romajiSegments(timedBoundaries: Set<Int> = emptySet()): List<RomajiSegment> {
    val kana = toHiragana(romajiReading() ?: surface)
    if (surface.isEmpty() || kana.none { it in syllables }) return emptyList()
    val ends = IntArray(kana.length + 1)
    val latin = romanize(kana, ends)
    val bases = readingBases(kana, ends, timedBoundaries)
    return buildList {
        var baseIndex = 0
        var writtenEnd = start
        var kanaEnd = 0
        var segmentStart = start
        var latinStart = 0
        while (writtenEnd < endExclusive) {
            val base = bases.getOrNull(baseIndex)
            if (base != null && base.start == writtenEnd) {
                writtenEnd = base.endExclusive
                kanaEnd += base.kana.length
                baseIndex++
            } else {
                writtenEnd++
                // Half-width and combining voicing marks can fold into the preceding kana.
                val offset = writtenEnd - start
                if (offset < surface.length && surface[offset] in "ﾞﾟ\u3099\u309a" &&
                    toHiragana(surface.substring(offset - 1, offset + 1)).length == 1
                ) {
                    writtenEnd++
                }
                kanaEnd++
            }
            val latinEnd = ends[kanaEnd]
            if (latinEnd == 0) continue
            val label = latin.substring(latinStart, latinEnd)
            val unchanged = writtenEnd - segmentStart == label.length &&
                    surface.regionMatches(segmentStart - start, label, 0, label.length)
            if (!unchanged && label.any { it in 'a'..'z' || it in macrons.values }) {
                // Keep the macron for a single base (動 → dō). A separately sung vowel
                // has its own timing, so write ろ / う as ro / u and ト / ー as to / o.
                val cut = writtenEnd - 1
                val extension = surface[cut - start]
                val vowel = if (cut > segmentStart && cut in timedBoundaries && extension in "うおウオｳｵーｰ") {
                    macrons.entries.firstOrNull { it.value == label.last() }?.key
                } else null
                if (vowel != null) {
                    val second = if (extension in "ーｰ") vowel.toString() else toRomaji(extension.toString())
                    add(RomajiSegment(segmentStart, cut, label.dropLast(1) + vowel))
                    add(RomajiSegment(cut, writtenEnd, second))
                } else {
                    add(RomajiSegment(segmentStart, writtenEnd, label))
                }
            }
            segmentStart = writtenEnd
            latinStart = latinEnd
        }
    }
}

/** Furigana and romaji must agree on the written boundaries of the same reading. */
fun ReadingToken.furiganaSegments(timedBoundaries: Set<Int> = emptySet()): List<KanjiReading> {
    val value = reading?.takeIf { it.isNotBlank() } ?: return emptyList()
    if (surface.indices.none { Character.isIdeographic(surface.codePointAt(it)) || surface[it].isDigit() }) {
        return emptyList()
    }
    return readingBases(toHiragana(value), null, timedBoundaries)
}

private fun ReadingToken.readingBases(
    kana: String,
    ends: IntArray?,
    timedBoundaries: Set<Int>
): List<KanjiReading> {
    val written = toHiragana(surface)
    if (written == kana || written.length == kana.length && written.all { it in syllables || it in "っー" }) {
        return emptyList()
    }
    if (reading != null && toHiragana(reading).length == kana.length) {
        alignKanji()?.let { return it }
    }
    // An indivisible compound can still have literal kana on either side, e.g. 今日も.
    var before = 0
    var after = 0
    if (surface.length == written.length) {
        val limit = minOf(written.length, kana.length) - 1
        while (before < limit && written[before] == kana[before]) before++
        while (before + after < limit && written[written.lastIndex - after] == kana[kana.lastIndex - after]) after++
    }
    val compound = KanjiReading(start + before, endExclusive - after, kana.substring(before, kana.length - after))
    // In a jukujikun such as 何故 (なぜ), the song can supply the missing boundaries.
    // Require one independent mora per ideograph and an actual time cut at each split.
    val limit = surface.length - after
    if (timedBoundaries.isEmpty() || compound.kana.length < 2 ||
        surface.codePointCount(before, limit) != compound.kana.length
    ) return listOf(compound)

    val syllableEnds = ends ?: IntArray(kana.length + 1).also { romanize(kana, it) }
    var offset = before
    val parts = mutableListOf<KanjiReading>()
    for ((index, char) in compound.kana.withIndex()) {
        val code = surface.codePointAt(offset)
        if (!Character.isIdeographic(code) || index > 0 && start + offset !in timedBoundaries ||
            char !in syllables || char in "ぁぃぅぇぉゃゅょゎゕゖん" || syllableEnds[before + index + 1] == 0
        ) return listOf(compound)
        val next = offset + Character.charCount(code)
        parts.add(KanjiReading(start + offset, start + next, char.toString()))
        offset = next
    }
    return parts
}
