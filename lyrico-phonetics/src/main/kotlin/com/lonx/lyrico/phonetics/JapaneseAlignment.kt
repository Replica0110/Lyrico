package com.lonx.lyrico.phonetics

/** A kanji's original UTF-16 range in the line, with its part of the word's reading in hiragana. */
data class KanjiReading(val start: Int, val endExclusive: Int, val kana: String)

// The native counter suffix り is restricted to one or two people.
internal fun peopleReading(surface: String, native: Boolean = true): String? = when (surface) {
    "1人", "１人", "一人" -> if (native) "ヒトリ" else "イチニン"
    "2人", "２人", "二人" -> if (native) "フタリ" else "ニニン"
    else -> null
}

/** A supplied reading for 人 fixes the reading of the preceding number as well. */
fun ReadingToken.withCounterReading(suffix: String): ReadingToken? {
    val native = when (toHiragana(suffix).lowercase()) {
        "り", "ri" -> true
        "にん", "nin" -> false
        else -> return null
    }
    return copy(reading = peopleReading(surface, native) ?: return null, pronunciation = null)
}

// Loaded only for split Japanese words. Keep one compact row per character, not a cache of lyrics.
private val kanjiReadings by lazy {
    val resource = PhoneticEngine::class.java.getResourceAsStream("/lyrico/phonetics/kanji-readings.tsv")
    resource?.bufferedReader()?.useLines { rows ->
        rows.associate { it.codePointAt(0) to it.substringAfter('\t') }
    }.orEmpty()
}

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
fun ReadingToken.alignKanji(): List<KanjiReading>? {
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
                    // 受け / 負った: the dictionary's final inflection is written as okurigana.
                    if (followingKana && raw.last() in "うくぐすつぬぶむるい") matchForms(candidate.dropLast(1), 1)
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
