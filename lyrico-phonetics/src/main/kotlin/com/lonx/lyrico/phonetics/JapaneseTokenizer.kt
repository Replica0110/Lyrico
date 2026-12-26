package com.lonx.lyrico.phonetics

internal enum class CharacterKind {
    DEFAULT, KANJI, HIRAGANA, KATAKANA, ALPHA, NUMERIC, SYMBOL, SPACE
}

internal fun characterKind(codePoint: Int): CharacterKind = when {
    Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint) -> CharacterKind.SPACE
    Character.isDigit(codePoint) -> CharacterKind.NUMERIC
    codePoint == 'ー'.code || codePoint in 0xff66..0xff9f -> CharacterKind.KATAKANA
    else -> when (Character.UnicodeScript.of(codePoint)) {
        Character.UnicodeScript.HAN -> CharacterKind.KANJI
        Character.UnicodeScript.HIRAGANA -> CharacterKind.HIRAGANA
        Character.UnicodeScript.KATAKANA -> CharacterKind.KATAKANA
        Character.UnicodeScript.LATIN -> CharacterKind.ALPHA
        else -> if (Character.isLetter(codePoint)) CharacterKind.DEFAULT else CharacterKind.SYMBOL
    }
}

internal class JapaneseTokenizer(private val dictionary: LpdDictionary) {
    private val unknownKeys = CharacterKind.entries.associateWith { kind ->
        val input = EncodedText("\u0001$kind")
        var exact: Int? = null
        dictionary.match(input, 0, input.text.length) { end, key ->
            if (end == input.text.length) exact = key
        }
        exact
    }

    private class Path(
        val previous: Path?,
        val end: Int,
        val right: Int,
        val cost: Long,
        val record: Int,
        val override: String?
    )

    /**
     * Viterbi over the whole line. Paths sharing an endpoint and right ID have identical future
     * costs. Keep only the cheapest one, and decode strings only along the final path.
     */
    fun tokenize(input: EncodedText, overrides: List<ReadingOverride>): List<ReadingToken> {
        val text = input.text
        val paths = arrayOfNulls<MutableMap<Int, Path>>(text.length + 1)
        paths[0] = mutableMapOf(0 to Path(null, 0, 0, 0, -1, null))
        var overrideIndex = 0
        var runEnd = 0
        var latinEnd = 0
        for (start in text.indices) {
            val previous = paths[start]?.values ?: continue
            paths[start] = null
            while (overrideIndex < overrides.size && overrides[overrideIndex].end <= start) overrideIndex++
            val next = overrides.getOrNull(overrideIndex)
            val forced = next?.takeIf { it.start == start }
            val limit = forced?.end ?: next?.start ?: text.length

            fun offer(end: Int, record: Int) {
                val left = if (record < 0) 0 else dictionary.leftId(record)
                val right = if (record < 0) 0 else dictionary.rightId(record)
                val localCost = if (record < 0) 0 else dictionary.cost(record)
                val best = previous.minBy { it.cost + dictionary.connection(it.right, left) }
                val cost = best.cost + dictionary.connection(best.right, left) + localCost
                val candidates = paths[end] ?: mutableMapOf<Int, Path>().also { paths[end] = it }
                if (cost < (candidates[right]?.cost ?: Long.MAX_VALUE)) {
                    candidates[right] = Path(best, end, right, cost, record, forced?.reading)
                }
            }

            fun offerKey(end: Int, key: Int) {
                for (record in dictionary.firstRecord(key) until dictionary.firstRecord(key + 1)) {
                    offer(end, record)
                }
            }

            var matched = false
            val kind = characterKind(text.codePointAt(start))
            // Keep mixed Latin identifiers such as 7days intact. Standalone numbers still
            // participate in dictionary matches for dates, counters and other Japanese words.
            if (forced == null && start >= latinEnd && (kind == CharacterKind.ALPHA || kind == CharacterKind.NUMERIC)) {
                latinEnd = start
                var hasLatin = false
                while (latinEnd < limit) {
                    val part = characterKind(text.codePointAt(latinEnd))
                    if (part != CharacterKind.ALPHA && part != CharacterKind.NUMERIC) break
                    hasLatin = hasLatin || part == CharacterKind.ALPHA
                    latinEnd = input.advance(latinEnd)
                }
                if (hasLatin) {
                    val key = unknownKeys[CharacterKind.ALPHA] ?: unknownKeys[CharacterKind.DEFAULT]
                    if (key == null) offer(latinEnd, -1) else offerKey(latinEnd, key)
                    continue
                }
            }
            if (kind != CharacterKind.ALPHA && text[start] != '\u0001') {
                dictionary.match(input, start, limit) { end, key ->
                    if (forced == null || end == forced.end) {
                        matched = true
                        offerKey(end, key)
                    }
                }
            }
            val group = kind == CharacterKind.KATAKANA || kind == CharacterKind.NUMERIC ||
                    kind == CharacterKind.ALPHA || kind == CharacterKind.SPACE
            val unknown = unknownKeys[kind] ?: unknownKeys[CharacterKind.DEFAULT]
            if (matched && (forced != null || !group || unknown == null)) continue
            if (runEnd <= start) {
                runEnd = input.advance(start)
                if (group) {
                    while (runEnd < limit && characterKind(text.codePointAt(runEnd)) == kind) {
                        runEnd = input.advance(runEnd)
                    }
                }
            }
            val end = forced?.end ?: runEnd
            if (unknown != null) offerKey(end, unknown) else offer(end, -1)
        }

        val best = checkNotNull(paths[text.length]).values.minBy {
            it.cost + dictionary.connection(it.right, 0)
        }
        return readPath(text, best)
    }

    private fun readPath(text: String, last: Path): List<ReadingToken> {
        var path = last
        val tokens = mutableListOf<ReadingToken>()
        var nextOverridden = false
        while (true) {
            val previous = path.previous ?: break
            val surface = text.substring(previous.end, path.end)
            val kind = characterKind(surface.codePointAt(0))
            // Some dictionaries assign the reading キゴウ even to spaces.
            val record = path.record.takeIf {
                it >= 0 && path.override == null && kind != CharacterKind.SYMBOL && kind != CharacterKind.SPACE
            }
            val reading = path.override ?: record?.let(dictionary::reading)
            val pronunciation = record?.let(dictionary::pronunciation)
            val kana = reading ?: surface.takeIf {
                kind == CharacterKind.HIRAGANA || kind == CharacterKind.KATAKANA
            }
            val current = ReadingToken(previous.end, path.end, surface, kana?.let(::toKatakana), pronunciation)
            val next = tokens.lastOrNull()
            // Some dictionaries tokenize 1人 as two ordinary entries. Apply the
            // counter reading only to the entire number and never across an override.
            val counter = if (next?.surface == "人" && next.reading == "ニン" &&
                path.override == null && !nextOverridden && surface.length == 1 && surface[0].isDigit() &&
                text.getOrNull(previous.end - 1)?.isDigit() != true &&
                text.getOrNull(next.endExclusive) != '前' && text.getOrNull(next.endExclusive) != '称'
            ) peopleReading(surface + next.surface) else null
            if (counter != null && next != null) {
                tokens[tokens.lastIndex] = ReadingToken(current.start, next.endExclusive, surface + next.surface, counter)
            } else if (current.reading?.endsWith('ッ') == true && next?.reading != null &&
                next.reading.first().acceptsSokuon()
            ) {
                // Inflections such as 出会っ / た must share a romanization unit (deatta).
                val spoken = if (current.pronunciation != null || next.pronunciation != null) {
                    (current.pronunciation ?: current.reading) + (next.pronunciation ?: next.reading)
                } else null
                tokens[tokens.lastIndex] = ReadingToken(
                    current.start, next.endExclusive, surface + next.surface, current.reading + next.reading, spoken
                )
            } else {
                tokens.add(current)
            }
            nextOverridden = path.override != null
            path = previous
        }
        tokens.reverse()
        return tokens
    }

    private fun Char.acceptsSokuon(): Boolean =
        this in 'カ'..'ヂ' || this in 'ツ'..'ド' || this in 'ハ'..'ポ' || this == 'ヴ'
}
