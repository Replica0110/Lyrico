package com.lonx.lyrico.phonetics.japanese

import com.lonx.lyrico.phonetics.ReadingToken

/** A kanji's original UTF-16 range in the line, with its part of the word's reading in hiragana. */
data class KanjiReading(val start: Int, val endExclusive: Int, val kana: String)

private class Alignment(
    val previous: Alignment?,
    val end: Int,
    val cost: Int,
    val label: KanjiReading?,
    var ambiguous: Boolean = previous?.ambiguous == true
)

/**
 * Align the already selected word reading. Literal kana must match, adjacent kanji require
 * reading evidence, and equally good splits are left unresolved. An isolated kanji between
 * kana anchors can also take a stem absent from the table (e.g. 取 in 受け取ろう).
 */
fun ReadingToken.alignKanji(): List<KanjiReading>? = alignKanji(emptySet())

internal fun ReadingToken.alignKanji(timedBoundaries: Set<Int>): List<KanjiReading>? {
    val value = reading ?: return null
    // Overrides may span an entire song. Bound the two dimensions of the alignment search.
    if (surface.length !in 2..64 || value.length !in 1..128) return null
    val written = toHiragana(surface)
    val kana = toHiragana(value)
    if (written.length != surface.length || kana.any { it !in 'ぁ'..'ゖ' && it != 'ー' }) return null

    val native = kana.endsWith('り')
    val counter = peopleReading(surface, native)
    if (counter != null && toKatakana(value) == counter) {
        val suffix = if (native) "り" else "にん"
        return listOf(KanjiReading(start, start + 1, kana.removeSuffix(suffix)), KanjiReading(start + 1, endExclusive, suffix))
    }

    // IPADIC stores calendar months as one word. The number and 月 may be timed separately.
    if (surface.endsWith('月') && surface.dropLast(1).all { it.isDigit() } &&
        kana.length > 2 && kana.endsWith("がつ")
    ) {
        val month = KanjiReading(endExclusive - 1, endExclusive, "がつ")
        // Only 11 and 12 have a separate units reading after じゅう. Keep 10 intact.
        val units = when (surface) {
            "11月", "１１月" -> "いち"
            "12月", "１２月" -> "に"
            else -> null
        }
        if (units != null && start + 1 in timedBoundaries && kana == "じゅう${units}がつ") {
            return listOf(
                KanjiReading(start, start + 1, "じゅう"),
                KanjiReading(start + 1, month.start, units),
                month
            )
        }
        return listOf(KanjiReading(start, month.start, kana.dropLast(2)), month)
    }

    var paths = mapOf(0 to Alignment(null, 0, 0, null))
    var i = 0
    var previousKanji: Int? = null
    while (i < written.length) {
        val code = written.codePointAt(i)
        val next = i + Character.charCount(code)
        val kanji = when {
            code == '々'.code -> previousKanji ?: return null
            Character.isIdeographic(code) -> code
            else -> null
        }
        val followingKana = next < written.length && written[next] in 'ぁ'..'ゖ'
        val isolated = previousKanji == null && (next == written.length || followingKana)
        val candidates = kanji?.let { kanjiReadings[it] }?.split(' ').orEmpty()
        val nextPaths = mutableMapOf<Int, Alignment>()
        for ((offset, path) in paths) {
            fun offer(end: Int, penalty: Int) {
                if (end > kana.length || (next == written.length && end != kana.length)) return
                val cost = path.cost + penalty
                val old = nextPaths[end]
                if (old != null && old.cost <= cost) {
                    // Multiple rules may yield the very same boundary.
                    if (old.cost == cost && old.previous !== path) old.ambiguous = true
                    return
                }
                val label = if (kanji == null) null else KanjiReading(start + i, start + next, kana.substring(offset, end))
                nextPaths[end] = Alignment(path, end, cost, label)
            }

            if (kanji == null) {
                if (written[i] == kana.getOrNull(offset)) offer(offset + 1, 0)
                continue
            }
            if (offset >= kana.length || kana[offset] in "ぁぃぅぇぉゃゅょゎっー") continue
            fun match(candidate: String, penalty: Int) {
                if (kana.startsWith(candidate, offset)) offer(offset + candidate.length, penalty)
            }

            fun matchForms(candidate: String, penalty: Int) {
                match(candidate, penalty)
                if (previousKanji == null) return
                candidate.voiced()?.let { match(it, penalty + 1) }
                if (kana[offset - 1] == 'っ' || kana[offset - 1] == 'ん') {
                    val h = "はひふへほ".indexOf(candidate.first())
                    if (h >= 0) match("ぱぴぷぺぽ"[h] + candidate.substring(1), penalty + 1)
                }
            }

            if (code == '々'.code) {
                path.label?.let { matchForms(it.kana, 0) }
                continue
            }
            for (raw in candidates) {
                val candidate = toHiragana(raw)
                matchForms(candidate, 0)
                if (candidate.length > 1) {
                    if (followingKana && raw.last() in "うくぐすつぬぶむるい") {
                        val stem = candidate.dropLast(1)
                        matchForms(stem, 1)
                        // Written kana may also cover part of the stem (すごす → 過ごし).
                        for (cut in 1 until stem.length) {
                            if (written.startsWith(stem.substring(cut), next)) matchForms(stem.take(cut), 1)
                        }
                    }
                    // An ichidan stem can precede a second verb, e.g. 出る + 会う → 出会う.
                    if (!followingKana && next < written.length && raw.last() == 'る' &&
                        raw[raw.lastIndex - 1] in "いきぎしじちぢにひびぴみりえけげせぜてでねへべぺめれ"
                    ) {
                        matchForms(candidate.dropLast(1), 2)
                    }
                    // 学校: がく becomes がっ before the following consonant.
                    if (next < written.length && !followingKana && candidate.last() in "くきつち") {
                        val following = kana.getOrNull(offset + candidate.length)
                        if (following != null && following in "かきくけこさしすせそたちつてとぱぴぷぺぽ") {
                            match(candidate.dropLast(1) + 'っ', 1)
                        }
                    }
                }
            }
            if (isolated) {
                if (next == written.length) {
                    offer(kana.length, 4)
                } else {
                    for (end in offset + 1 until kana.length) {
                        if (kana[end] == written[next]) offer(end, 4)
                    }
                }
            }
        }
        if (nextPaths.isEmpty()) return null
        paths = nextPaths
        previousKanji = kanji
        i = next
    }

    var path = paths[kana.length]?.takeUnless { it.ambiguous } ?: return null
    val labels = mutableListOf<KanjiReading>()
    while (true) {
        path.label?.let(labels::add)
        path = path.previous ?: break
    }
    labels.reverse()
    return labels.takeIf { it.isNotEmpty() }
}

private fun String.voiced(): String? {
    val index = "かきくけこさしすせそたちつてとはひふへほ".indexOf(first())
    if (index < 0) return null
    return "がぎぐげござじずぜぞだぢづでどばびぶべぼ"[index] + substring(1)
}
