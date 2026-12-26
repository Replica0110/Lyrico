package com.lonx.lyrico.phonetics.japanese

import com.lonx.lyrico.phonetics.PhoneticEngine
import com.lonx.lyrico.phonetics.text.ReadingOverride

// Shared by timed kanji alignment and the fallback for unknown verb spellings.
internal val kanjiReadings by lazy {
    val resource = PhoneticEngine::class.java.getResourceAsStream("/lyrico/phonetics/kanji-readings.tsv")
    resource?.bufferedReader()?.useLines { rows ->
        rows.associate { it.codePointAt(0) to it.substringAfter('\t') }
    }.orEmpty()
}

/** Only infer an unknown stem when the written negative ending identifies one kun reading. */
internal fun unknownNegativeVerb(text: String, start: Int, afterKanji: Int, limit: Int): ReadingOverride? {
    if (afterKanji + 2 > limit) return null
    val end = when {
        text[afterKanji + 1] == 'ず' -> afterKanji + 2
        afterKanji + 3 <= limit && text.startsWith("ない", afterKanji + 1) -> afterKanji + 3
        else -> return null
    }
    // Negative forms of godan verbs use the a-row (e.g. 読まない → 読む).
    val row = "わかがさたなばまら".indexOf(text[afterKanji])
    if (row < 0) return null
    val ending = "うくぐすつぬぶむる"[row]
    val reading = kanjiReadings[text.codePointAt(start)]?.split(' ')?.singleOrNull {
        it.length > 1 && it.last() == ending && it.all { c -> c in 'ぁ'..'ゖ' }
    } ?: return null
    return ReadingOverride(start, end, reading.dropLast(1) + text.substring(afterKanji, end))
}
