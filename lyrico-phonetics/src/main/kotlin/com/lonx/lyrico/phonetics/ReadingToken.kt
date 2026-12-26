package com.lonx.lyrico.phonetics

/** A contiguous UTF-16 range of the original line. A null reading means keep [surface]. */
data class ReadingToken(
    val start: Int,
    val endExclusive: Int,
    val surface: String,
    val reading: String?,
    val pronunciation: String? = null,
    /** Original override key when its reading has been split into individual syllables. */
    val overrideWord: String? = null
)
