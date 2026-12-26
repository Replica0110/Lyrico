package com.lonx.lyrico.phonetics.japanese

import com.lonx.lyrico.phonetics.ReadingToken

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
