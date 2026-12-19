package com.lonx.audiotag.model

object AudioTagKeys {
    // These keys describe the same field. Clear obsolete spellings only when that field changes.
    private val aliases = mapOf(
        "TITLE" to listOf("TIT2"),
        "ARTIST" to listOf("TPE1"),
        "ALBUM" to listOf("TALB"),
        "GENRE" to listOf("TCON"),
        "DATE" to listOf("YEAR", "TYER", "TDAT"),
        "LANGUAGE" to listOf("TLAN"),
        "TRACKNUMBER" to listOf("TRACK", "TRCK"),
        "ALBUMARTIST" to listOf("ALBUM ARTIST", "TPE2", "AART"),
        "DISCNUMBER" to listOf("DISC", "TPOS", "DISKNUMBER"),
        "COMPOSER" to listOf("TCOM", "©WRT"),
        "COMMENT" to listOf("COMM"),
        "LYRICIST" to listOf("TEXT", "LYRICS BY"),
        "LYRICS" to listOf("UNSYNCED LYRICS", "USLT", "LYRIC", "LYRICSENG"),
        "COPYRIGHT" to listOf("TCOP", "CPRO", "©CPY"),
        "RATING" to listOf("POPM", "RATE"),
        "REPLAYGAIN_TRACK_GAIN" to emptyList(),
        "REPLAYGAIN_TRACK_PEAK" to emptyList(),
        "REPLAYGAIN_ALBUM_GAIN" to emptyList(),
        "REPLAYGAIN_ALBUM_PEAK" to emptyList(),
        "REPLAYGAIN_REFERENCE_LOUDNESS" to emptyList()
    )

    // A display fallback may coexist with a standard field, so it never implies a deletion.
    private val fallbacks = mapOf(
        "GENRE" to listOf("STYLE", "SUBGENRE", "MOOD"),
        "ALBUMARTIST" to listOf("ALBUMARTISTSORT"),
        "COMMENT" to listOf("DESCRIPTION"),
        "LYRICIST" to listOf("WRITER")
    )
    private val readKeys = aliases.mapValues { (key, names) -> listOf(key) + names + fallbacks[key].orEmpty() }
    private val reserved = readKeys.values.flatten().toSet() +
        setOf("PICTURE", "TIT1", "COVER ART (FRONT)", "COVER ART (BACK)")

    fun isReserved(key: String): Boolean = key.trim().uppercase() in reserved

    fun aliasesFor(key: String): List<String> = aliases[key].orEmpty()

    internal fun readKeys(key: String): List<String> = readKeys.getValue(key)

    internal fun expandUpdates(updates: Map<String, String>): Map<String, String> = buildMap {
        for ((key, value) in updates) {
            put(key, value)
            aliasesFor(key).forEach { put(it, "") }
        }
    }
}
