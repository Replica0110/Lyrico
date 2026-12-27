package com.lonx.lyrico.domain.lyrics.document

import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationOutput
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.JapaneseReading
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.document.LyricsDocument
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentLine
import com.lonx.lyrico.data.lyrics.document.LyricsTrack
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.ReadingToken
import com.lonx.lyrico.phonetics.cantonese.withoutTones
import com.lonx.lyrico.phonetics.japanese.toHiragana
import java.util.Locale

internal fun LyricsDocument.annotateLyrics(
    options: AnnotationOptions,
    format: LyricsFormat,
    songLanguage: String? = null,
    annotate: (PhoneticLanguage, String, Map<String, String>) -> List<ReadingToken>
): LyricsDocument {
    if (!options.enabled) return this
    val original = tracks.firstOrNull { it.type == LyricsTrackType.Original } ?: return this
    // TTML 写入器只输出有起点的段落。局部注音不能因此丢掉未定时的正文。
    if (format == LyricsFormat.TTML && hasUntimedOriginalText()) return this
    val language = annotationLanguage(options.language, songLanguage) ?: return this
    val global = when (language) {
        PhoneticLanguage.JAPANESE -> options.japaneseOverrides
        PhoneticLanguage.CANTONESE -> options.cantoneseOverrides
    }
    val overrides = if (options.songOverrides.isEmpty()) global else global + options.songOverrides
    val missingOnly = options.policy == AnnotationPolicy.MISSING
    val replace = options.policy == AnnotationPolicy.REPLACE
    val romanizations = tracks.filter { it.type == LyricsTrackType.Romanization && it.matchesLanguage(language) }
    val sidecars = romanizations.flatMap { it.lines }
    val occupied = sidecars.filterNot { it.isBlankOrPlaceholder() }
        .groupBy { it.linkedOriginalIndex(original.lines) } - null
    val allowLine = !missingOnly || occupied.isEmpty()
    val wantLine = options.output != AnnotationOutput.RUBY || format != LyricsFormat.TTML
    val wantRuby = format == LyricsFormat.TTML && options.output != AnnotationOutput.LINE &&
            (!missingOnly || original.lines.none { line -> line.words.any { it.ruby.isNotEmpty() } })
    if (!wantRuby && !(allowLine && wantLine)) return this
    // Even unknown kana can be romanized directly or have their previous romaji removed.
    val directKana = language == PhoneticLanguage.JAPANESE &&
            (options.japanese == JapaneseReading.ROMAJI || (replace && wantRuby))

    // LRC has no track labels. The parser assumes a reading comes before any translations,
    // but the user can also put it last or omit translations altogether.
    val lrc = sourceFormat != null && sourceFormat != LyricsFormat.TTML
    val assigned = if (lrc) sidecars.associateBy { it.linkedOriginalIndex(original.lines) } else emptyMap()
    val alternatives = if (lrc) {
        tracks.filter { it.type == LyricsTrackType.Translation }.flatMap { it.lines }
            .groupBy { it.linkedOriginalIndex(original.lines) }
    } else emptyMap()

    val generated = mutableMapOf<Int, LyricsDocumentLine>()
    val recognized = mutableMapOf<Int, LyricsDocumentLine>()
    val removedReadings = mutableSetOf<LyricsDocumentLine>()
    val cache = mutableMapOf<String, List<ReadingToken>>()
    val previousReadings = mutableMapOf<Pair<String, Boolean>, List<ReadingToken>>()

    // An override may have changed the reading since the last generation.
    fun matchesBeforeOverride(text: String, candidate: LyricsDocumentLine): Boolean {
        val songHit = options.songOverrides.keys.any { it.isNotBlank() && it in text }
        val globalHit = global.keys.any { it.isNotBlank() && it in text }
        if (!songHit && !globalHit) return false

        fun matches(useGlobal: Boolean): Boolean {
            val tokens = previousReadings.getOrPut(text to useGlobal) {
                annotate(language, text, if (useGlobal) global else emptyMap())
            }
            if (tokens.isEmpty() || tokens.any { it.reading.isNullOrBlank() && it.surface.hasIdeograph() }) return false
            val previous = candidate.annotationLine(tokens, language, options, timed = false)
            return previous.text != text && candidate.matchesReading(previous, language, tokens, options)
        }
        return (songHit && globalHit && matches(useGlobal = true)) || matches(useGlobal = false)
    }

    val originals = original.lines.mapIndexed { index, line ->
        val allowHere = allowLine && (replace || index !in occupied)
        if ((!wantRuby && !allowHere) || line.startMs == null || line.isBlankOrPlaceholder()) {
            return@mapIndexed line
        }
        val text = line.visibleText()
        // Only dictionary results are shared. Ruby and word boundaries belong to each performance.
        val tokens = cache.getOrPut(text) { annotate(language, text, overrides) }
        if (tokens.isEmpty()) return@mapIndexed line
        val readings = if (replace) tokens else line.preferRuby(tokens, language, options.songOverrides)
        if (readings.none { !it.reading.isNullOrBlank() || (directKana && it.surface.any(::isKana)) }) {
            return@mapIndexed line
        }
        val hasRuby = line.words.any { it.ruby.isNotEmpty() }
        // Keep a complete reading line on a dictionary miss. Ruby can still be
        // replaced independently on bases that do not overlap the unknown text.
        val missingReadings = if (replace && (index in occupied || hasRuby)) {
            readings.filter { it.reading.isNullOrBlank() && it.surface.hasIdeograph() }
        } else emptyList()
        val ruby = if (wantRuby) {
            line.withRuby(readings, language, options, missingReadings, hasReadingLine = index in occupied)
        } else null
        val outputLine = ruby?.line ?: line
        if (missingReadings.isNotEmpty()) return@mapIndexed outputLine
        val needsLine = wantLine || ruby?.coverage == RubyCoverage.NEEDS_LINE ||
                (ruby != null && language == PhoneticLanguage.JAPANESE && options.japanese != JapaneseReading.ROMAJI &&
                        overrides.changesKanaIn(readings))
        if (!needsLine) {
            if (replace && index in occupied) {
                val existing = occupied.getValue(index)
                if (ruby?.coverage == RubyCoverage.ANNOTATED) {
                    removedReadings.addAll(existing)
                } else {
                    // A previous reading line can use either the written kana or the dictionary spelling.
                    val expected = line.annotationLine(readings, language, options, timed = false)
                    existing.filterTo(removedReadings) {
                        it.matchesReading(expected, language, readings, options, originalKana = text)
                    }
                }
            }
            return@mapIndexed outputLine
        }
        if (allowHere) {
            val timed = options.followWords && format != LyricsFormat.PLAIN_LRC
            val generatedLine = line.annotationLine(readings, language, options, timed)
            if (generatedLine.text.isBlank()) return@mapIndexed outputLine
            fun matches(candidate: LyricsDocumentLine): Boolean =
                candidate.matchesReading(generatedLine, language, readings, options) ||
                    (replace && overrides.isNotEmpty() && matchesBeforeOverride(text, candidate))

            val verified = alternatives[index]?.let { candidates ->
                val assignedLine = assigned[index]
                if (assignedLine?.let(::matches) == true) return@let null
                val match = candidates.firstOrNull(::matches)
                // 副轨顺序可互换。第二列含汉字且没有认出其他列的读音时，保留这一组。
                if (replace && match == null && assignedLine?.visibleText()?.hasIdeograph() == true) {
                    return@mapIndexed line
                }
                match
            }
            // Skip a redundant kana line unless it replaces an existing reading.
            if (generatedLine.text != text || (replace && (index in occupied || verified != null))) {
                if (verified != null) {
                    recognized[index] = verified
                    if (!replace) return@mapIndexed outputLine
                }
                generated[index] = generatedLine
            }
            // Switching to line output still retires the old Ruby when the source is already kana.
            if (replace && format == LyricsFormat.TTML && !wantRuby && hasRuby) {
                return@mapIndexed line.withoutRuby()
            }
        }
        outputLine
    }

    if (missingOnly && recognized.isNotEmpty()) generated.clear()
    if (generated.isEmpty() && originals == original.lines && removedReadings.isEmpty()) return this
    val tag = when {
        language == PhoneticLanguage.CANTONESE -> "yue-Latn"
        options.japanese == JapaneseReading.HIRAGANA -> "ja-Hira"
        options.japanese == JapaneseReading.KATAKANA -> "ja-Kana"
        else -> "ja-Latn"
    }
    // TTML labels the entire track with a single script. Never append e.g. romaji to ja-Hira.
    val target = romanizations.lastOrNull { format != LyricsFormat.TTML || it.language.readingScript == tag.substringAfter('-') }
    val result = tracks.mapNotNull { track ->
        when {
            track === original -> track.copy(lines = originals)
            track in romanizations -> {
                val kept = track.lines.filterNot { line ->
                    val index = line.linkedOriginalIndex(original.lines)
                    index in generated || line in removedReadings
                }
                if (track === target && generated.isNotEmpty()) {
                    val combined = (kept + generated.values).sortedBy { it.linkedOriginalIndex(original.lines) }
                    track.copy(language = if (kept.isEmpty()) tag else track.language, lines = combined)
                } else if (kept.isEmpty()) null else track.copy(lines = kept)
            }
            // Restore the displaced translation when a later column was the actual reading.
            replace && recognized.isNotEmpty() && track.type == LyricsTrackType.Translation -> {
                val kept = track.lines.mapNotNull { line ->
                    val index = line.linkedOriginalIndex(original.lines)
                    if (line === recognized[index]) assigned[index] else line
                }
                if (kept.isEmpty()) null else track.copy(lines = kept)
            }
            else -> track
        }
    }.toMutableList()
    if (target == null && generated.isNotEmpty()) {
        result.add(LyricsTrack(LyricsTrackType.Romanization, tag, generated.values.toList()))
    }
    return copy(tracks = result)
}

private val String?.readingScript: String
    get() = Locale.forLanguageTag(orEmpty().replace('_', '-')).script

internal val String?.usesKanaSpacing: Boolean
    get() = when (readingScript) {
        "Hira", "Kana" -> true
        else -> false
    }

private fun LyricsTrack.matchesLanguage(selected: PhoneticLanguage): Boolean {
    val tag = language?.lowercase()?.replace('_', '-')
    val primary = if (tag?.startsWith("zh-yue") == true) "yue" else tag?.substringBefore('-')
    if (primary.isNullOrBlank() || primary == "und" || primary == "latn") return true
    return when (selected) {
        PhoneticLanguage.JAPANESE -> primary == "ja" || primary == "jpn"
        PhoneticLanguage.CANTONESE -> primary == "yue" || primary == "zh"
    }
}

internal fun LyricsDocument.annotationLanguage(
    mode: AnnotationLanguage,
    songLanguage: String? = null
): PhoneticLanguage? {
    when (mode) {
        AnnotationLanguage.JAPANESE -> return PhoneticLanguage.JAPANESE
        AnnotationLanguage.CANTONESE -> return PhoneticLanguage.CANTONESE
        AnnotationLanguage.AUTO -> Unit
    }
    val original = tracks.firstOrNull { it.type == LyricsTrackType.Original } ?: return null
    val lrcLanguage = metadata.extra.entries.firstOrNull {
        it.key.equals("lang", ignoreCase = true) || it.key.equals("language", ignoreCase = true)
    }?.value
    for (value in listOfNotNull(original.language, metadata.language, lrcLanguage, songLanguage)) {
        val tag = value.trim().lowercase().replace('_', '-').removePrefix("zh-")
        when (tag.substringBefore('-')) {
            "ja", "jpn", "japanese", "日语", "日語", "日本語" -> return PhoneticLanguage.JAPANESE
            "yue", "cantonese", "粤语", "粵語", "广东话", "廣東話" -> return PhoneticLanguage.CANTONESE
        }
    }
    // Neither traditional characters nor a region tag distinguish Cantonese from Mandarin.
    var japanese = false
    var cantonese = false
    for (line in original.lines) {
        val text = line.visibleText()
        japanese = japanese || text.any(::isKana) ||
                line.words.any { word -> word.ruby.any { it.text.any(::isKana) } }
        cantonese = cantonese || text.any { it in "佢哋唔冇喺咗嘅啲嚟嘢嗰噉" }
        if (japanese && cantonese) return null
    }
    return when {
        japanese -> PhoneticLanguage.JAPANESE
        cantonese -> PhoneticLanguage.CANTONESE
        else -> null
    }
}

internal fun isKana(char: Char) = char in 'ぁ'..'ゖ' || char in 'ァ'..'ヺ' || char in 'ｦ'..'ﾝ'

private fun Map<String, String>.changesKanaIn(readings: List<ReadingToken>): Boolean =
    isNotEmpty() && readings.any { token ->
        // Check the selected reading first. A longer override may shadow a shorter one,
        // and a token joined across a small っ can contain more than one word.
        if (token.surface.hasIdeograph()) return@any false
        val reading = token.reading ?: return@any false
        toHiragana(token.surface) != toHiragana(reading) && any { (word, value) ->
            word.any(::isKana) && value.isNotBlank() &&
                    word in token.surface && toHiragana(word) != toHiragana(value)
        }
    }

private fun LyricsDocumentLine.matchesReading(
    generated: LyricsDocumentLine,
    language: PhoneticLanguage,
    readings: List<ReadingToken>,
    options: AnnotationOptions,
    originalKana: String? = null
): Boolean {
    fun key(text: String): String {
        val normalized = when (language) {
            PhoneticLanguage.JAPANESE -> toHiragana(text)
            PhoneticLanguage.CANTONESE -> withoutTones(text)
        }
        return normalized.filterNot { it.isWhitespace() }.lowercase()
    }
    val candidate = key(visibleText())
    if (candidate == key(generated.text) || (originalKana != null && candidate == key(originalKana))) return true
    if (language != PhoneticLanguage.JAPANESE) return false
    val alternate = if (options.japanese == JapaneseReading.ROMAJI) JapaneseReading.HIRAGANA else JapaneseReading.ROMAJI
    return candidate == key(annotationLine(readings, language, options.copy(japanese = alternate), timed = false).text)
}
