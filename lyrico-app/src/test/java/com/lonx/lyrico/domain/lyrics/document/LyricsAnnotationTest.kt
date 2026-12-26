package com.lonx.lyrico.domain.lyrics.document

import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationOutput
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.JapaneseReading
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.defaultLyricsLineOrder
import com.lonx.lyrico.data.lyrics.document.LyricsDocument
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentLine
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentRubySyllable
import com.lonx.lyrico.data.lyrics.document.LyricsDocumentWord
import com.lonx.lyrico.data.lyrics.document.LyricsTrack
import com.lonx.lyrico.data.lyrics.document.LyricsTrackType
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.ReadingToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsAnnotationTest {
    private val enabled = AnnotationOptions(enabled = true)
    private val today = listOf(
        ReadingToken(0, 2, "今日", "キョウ", "キョー"),
        ReadingToken(2, 3, "は", "ハ", "ワ")
    )

    @Test
    fun disabledAndAmbiguousTraditionalChineseSkipDictionaries() {
        val document = PlainLrcParser.parse("[00:01.00]銀行")
        for (options in listOf(AnnotationOptions(language = AnnotationLanguage.CANTONESE), enabled)) {
            assertSame(document, document.annotateLyrics(options, LyricsFormat.PLAIN_LRC, "zh-Hant-HK") { _, _, _ ->
                error("No supported language selected")
            })
        }
    }

    @Test
    fun languagePriorityUsesManualSelectionThenTrackThenSongThenDistinctiveText() {
        val source = PlainLrcParser.parse("[00:01.00]我唔知")
        val tagged = source.copy(tracks = listOf(source.tracks.single().copy(language = "ja-JP")))
        val auto = AnnotationLanguage.AUTO
        assertEquals(PhoneticLanguage.CANTONESE, tagged.annotationLanguage(AnnotationLanguage.CANTONESE, "ja"))
        assertEquals(PhoneticLanguage.JAPANESE, tagged.annotationLanguage(auto, "yue"))
        assertEquals(PhoneticLanguage.JAPANESE, source.annotationLanguage(auto, "jpn"))
        assertEquals(PhoneticLanguage.CANTONESE, source.annotationLanguage(auto))
    }

    @Test
    fun repeatedLinesReuseTokensButAlignEachPerformanceSeparately() {
        val raw = """
            [00:01.00]今[00:01.20]日[00:01.50]は[00:02.00]
            [00:03.00]今日[00:03.75]は[00:04.00]
        """.trimIndent()
        val document = VerbatimLrcParser.parse(raw)
        var calls = 0
        val annotated = document.annotateLyrics(enabled, LyricsFormat.VERBATIM_LRC) { language, text, _ ->
            assertEquals(PhoneticLanguage.JAPANESE, language)
            assertEquals("今日は", text)
            calls++
            today
        }
        assertEquals(1, calls)
        assertEquals(document.tracks.first(), annotated.tracks.first())
        val lines = annotated.readings()
        assertEquals(listOf("kyō wa", "kyō wa"), lines.map { it.visibleText() })
        assertEquals(listOf(1000L, 1500L, 3000L, 3750L), lines.flatMap { it.words }.map { it.startMs })
        assertEquals(listOf(1500L, 2000L, 3750L, 4000L), lines.flatMap { it.words }.map { it.endMs })
        val reread = VerbatimLrcParser.parse(VerbatimLrcWriter.write(annotated))
        assertSame(reread, reread.annotateLyrics(enabled, LyricsFormat.VERBATIM_LRC) { _, _, _ -> today })
    }

    @Test
    fun rubyAcrossTimedWordsFallsBackToALineWithoutChangingTheSource() {
        val document = EnhancedLrcParser.parse("[00:01.00]v2:<00:01.00>今<00:01.20>日<00:01.50>は<00:02.00>")
        val options = enabled.copy(output = AnnotationOutput.RUBY, followWords = false)
        val result = document.annotateLyrics(options, LyricsFormat.TTML) { _, _, _ -> today }
        assertEquals(document.tracks.first(), result.tracks.first())
        val line = result.readings().single()
        assertEquals("v2", line.agentId)
        assertEquals("kyō wa", line.text)
        assertTrue(line.words.isEmpty())
    }

    @Test
    fun romajiSpacesSharedBasesWithoutChangingTheWordLevelReading() {
        val source = EnhancedLrcParser.parse(
            "[00:01.00]<00:01.00>鼓<00:01.12>動<00:02.03>\n" +
                "[00:03.00]<00:03.00>鼓動<00:04.00>"
        )
        val options = enabled.copy(language = AnnotationLanguage.JAPANESE, output = AnnotationOutput.BOTH)
        val tokens = listOf(ReadingToken(0, 2, "鼓動", "コドウ"))
        val result = source.annotateLyrics(options, LyricsFormat.TTML) { _, _, _ -> tokens }
        val reread = TtmlParser.parse(TtmlWriter.write(result))
        val words = reread.tracks.first().lines.flatMap { it.words }
        assertEquals(listOf("鼓", "動", "鼓動"), words.map { it.text })
        assertEquals(listOf("ko", "dō", "ko dō"), words.map { it.ruby.single().text })
        assertEquals(listOf(1000L, 1120L, 3000L), words.map { it.ruby.single().startMs })
        assertEquals(listOf(1120L, 2030L, 4000L), words.map { it.ruby.single().endMs })
        assertEquals(listOf("kodō", "kodō"), reread.readings().map { it.visibleText() })
        val katakana = source.annotateLyrics(options.copy(japanese = JapaneseReading.KATAKANA),
            LyricsFormat.TTML) { _, _, _ -> tokens }
        assertEquals(listOf("コ", "ドウ"), katakana.tracks.first().lines.first().words.map { it.ruby.single().text })
    }

    @Test
    fun unresolvedWordDoesNotDiscardOtherRubyOrForceAnExtraReadingLine() {
        val source = EnhancedLrcParser.parse(
            "[00:01.00]<00:01.00>今<00:01.30>日<00:01.55>は<00:01.65>雨<00:02.00>"
        )
        val options = enabled.copy(output = AnnotationOutput.RUBY)
        val result = source.annotateLyrics(options, LyricsFormat.TTML) { _, _, _ ->
            today + ReadingToken(3, 4, "雨", "アメ")
        }
        val line = result.tracks.single().lines.single()
        assertEquals(source.tracks.single().lines.single().words.take(2), line.words.take(2))
        assertEquals(LyricsDocumentRubySyllable(1550, 1650, "wa"), line.words[2].ruby.single())
        assertEquals(LyricsDocumentRubySyllable(1650, 2000, "ame"), line.words.last().ruby.single())
    }

    @Test
    fun fillPreservesExistingSyllableAndCompletesItsWord() {
        val first = LyricsDocumentWord(1000, 1200, "鼓", listOf(LyricsDocumentRubySyllable(1000, 1200, "こ")))
        val line = LyricsDocumentLine(startMs = 1000, endMs = 2000,
            words = listOf(first, LyricsDocumentWord(1200, 2000, "動")))
        val source = LyricsDocument(tracks = listOf(LyricsTrack(LyricsTrackType.Original, lines = listOf(line))))
        val options = enabled.copy(output = AnnotationOutput.BOTH, policy = AnnotationPolicy.FILL,
            japanese = JapaneseReading.HIRAGANA)
        val result = source.annotateLyrics(options, LyricsFormat.TTML) { _, _, _ ->
            listOf(ReadingToken(0, 2, "鼓動", "コドウ"))
        }
        val words = result.tracks.first().lines.single().words
        assertSame(first, words.first())
        assertEquals("どう", words.last().ruby.single().text)
        assertEquals("こどう", result.readings().single().visibleText())
    }

    @Test
    fun kanaJoinsTimedWordsWhileExistingRomanizationsKeepWriterSpacing() {
        val source = EnhancedLrcParser.parse("[00:01.00]<00:01.00>今日<00:02.00>は<00:03.00>")
        val options = enabled.copy(output = AnnotationOutput.RUBY, japanese = JapaneseReading.KATAKANA)
        val result = source.annotateLyrics(options, LyricsFormat.ENHANCED_LRC) { _, _, _ -> today }
        assertEquals("キョウハ", result.readings().single().visibleText())
        assertTrue(EnhancedLrcWriter.write(result).contains("<00:01.000>キョウ<00:02.000>ハ"))
        assertEquals("キョウハ", TtmlParser.parse(TtmlWriter.write(result)).readings().single().visibleText())
        val sourceTrack = source.tracks.first().copy(type = LyricsTrackType.Romanization)
        val existing = source.copy(tracks = source.tracks + sourceTrack)
        assertTrue(EnhancedLrcWriter.write(existing).contains("<00:01.000>今日 <00:02.000>は"))
    }

    @Test
    fun policiesPreserveTranslationAndUnresolvedReadings() {
        val source = PlainLrcParser.parse("""
            [00:01.00]今日は
            [00:01.00]existing
            [00:01.00]今天
            [00:02.00]今日は
            [00:02.00]今日好
            [00:03.00]ABC
            [00:03.00]unknown
            [00:03.00]英语
        """.trimIndent())
        assertSame(source, source.annotateLyrics(enabled, LyricsFormat.PLAIN_LRC) { _, _, _ -> error("Already annotated") })
        fun lyrics(policy: AnnotationPolicy) = source.annotateLyrics(enabled.copy(policy = policy), LyricsFormat.PLAIN_LRC) {
            _, text, _ -> if (text == "今日は") today else listOf(ReadingToken(0, 3, "ABC", null))
        }
        val filled = lyrics(AnnotationPolicy.FILL)
        val replaced = lyrics(AnnotationPolicy.REPLACE)
        assertEquals(listOf("existing", "kyō wa", "unknown"), filled.readings().map { it.text })
        assertEquals(listOf("kyō wa", "kyō wa", "unknown"), replaced.readings().map { it.text })
        val translation = source.tracks.single { it.type == LyricsTrackType.Translation }
        assertTrue(translation in filled.tracks && translation in replaced.tracks)
    }

    @Test
    fun untimedRubyExcludesOkuriganaAndInheritsLineTiming() {
        val source = PlainLrcParser.parse("[00:03.00]お茶を食べる")
        val options = enabled.copy(output = AnnotationOutput.BOTH, japanese = JapaneseReading.HIRAGANA)
        val result = source.annotateLyrics(options, LyricsFormat.TTML) { _, _, _ -> listOf(
            ReadingToken(0, 2, "お茶", "オチャ"),
            ReadingToken(2, 3, "を", "ヲ", "オ"),
            ReadingToken(3, 6, "食べる", "タベル")
        ) }
        val reread = TtmlParser.parse(TtmlWriter.write(result))
        val words = reread.tracks.first().lines.single().words
        assertEquals("お茶を食べる", words.joinToString("") { it.text })
        val annotated = words.filter { it.ruby.isNotEmpty() }
        assertEquals(listOf("茶", "食"), annotated.map { it.text })
        assertEquals(listOf("ちゃ", "た"), annotated.map { it.ruby.single().text })
        assertTrue(annotated.all { it.startMs!! >= 3000 && it.endMs!! <= 3500 })
        assertEquals("おちゃをたべる", reread.readings().single().visibleText())
    }

    @Test
    fun songOverridesPrecedeSourceRubyWhichPrecedesGlobalOverrides() {
        val line = LyricsDocumentLine(startMs = 1000, endMs = 3000, linkKey = "a", words = listOf(
            LyricsDocumentWord(1000, 2000, "宇宙", listOf(LyricsDocumentRubySyllable(1000, 2000, "そら"))),
            LyricsDocumentWord(2000, 3000, "宇宙")
        ))
        val source = LyricsDocument(tracks = listOf(LyricsTrack(LyricsTrackType.Original, lines = listOf(line))))
        val options = enabled.copy(japaneseOverrides = mapOf("宇宙" to "うちゅう"),
            policy = AnnotationPolicy.FILL, output = AnnotationOutput.BOTH)
        fun apply(overrides: Map<String, String>) =
            source.annotateLyrics(options.copy(songOverrides = overrides), LyricsFormat.TTML) { _, text, readings ->
                assertEquals("宇宙宇宙", text)
                val reading = readings.getValue("宇宙")
                listOf(ReadingToken(0, 2, "宇宙", reading), ReadingToken(2, 4, "宇宙", reading))
            }
        val result = apply(emptyMap())
        assertEquals("sora uchū", result.readings().single().visibleText())
        assertEquals("a", result.readings().single().linkKey)
        val annotated = result.tracks.first().lines.single().words
        assertSame(line.words.first(), annotated.first())
        assertEquals("u chū", annotated.last().ruby.single().text)
        assertEquals("hoshi hoshi", apply(mapOf("宇宙" to "ほし")).readings().single().visibleText())
    }

    @Test
    fun cantoneseTonesAreOptionalAndSharedTimestampsStayTogether() {
        val source = VerbatimLrcParser.parse("[00:01.00]銀行[00:02.00]！[00:03.00]")
        val options = enabled.copy(output = AnnotationOutput.BOTH, tones = false)
        val result = source.annotateLyrics(options, LyricsFormat.TTML, "zh-yue") { _, _, _ -> listOf(
            ReadingToken(0, 1, "銀", "ngan4"),
            ReadingToken(1, 2, "行", "hong4"),
            ReadingToken(2, 3, "！", null)
        ) }
        val words = result.readings().single().words
        assertEquals(listOf("ngan hong", "！"), words.map { it.text })
        assertEquals(listOf(1000L, 2000L), words.map { it.startMs })
        val reread = TtmlParser.parse(TtmlWriter.write(result))
        assertEquals("ngan hong！", reread.readings().single().visibleText())
        val ruby = reread.tracks.first().lines.single().words.first().ruby
        assertEquals(LyricsDocumentRubySyllable(1000, 2000, "ngan hong"), ruby.single())
    }

    @Test
    fun localLrcInsertionKeepsBomTagsRepeatsAndOriginalLineEndings() {
        val raw = "\uFEFF[ar:名]\r\n[offset:+200]\r\nNotes\n[00:01.00][00:02.00]今日は\r\n[00:01.00][00:02.00]今天"
        val document = PlainLrcParser.parse(raw)
        val result = document.annotateLyrics(enabled, LyricsFormat.PLAIN_LRC) { _, _, _ -> today }
        val output = result.writeAnnotated(raw, LyricsFormat.PLAIN_LRC, document)
        assertEquals(raw.replace("今日は", "今日は\r\n[00:01.000]kyō wa\r\n[00:02.000]kyō wa"), output)
        assertEquals(listOf(1000L, 2000L), PlainLrcParser.parse(output).readings().map { it.startMs })
    }

    @Test
    fun localLrcReplacementPreservesAdditionalColumnsAndOtherVocalists() {
        val raw = "[00:01.00]v2:<00:01.00>今日<00:02.00>は<00:03.00>\n" +
                "[00:01.00]v1:ABC\n[00:01.00]v2:old\n[00:01.00]v2:今天\n[00:01.00]v2:extra\n"
        val document = EnhancedLrcParser.parse(raw)
        val result = document.annotateLyrics(enabled.copy(policy = AnnotationPolicy.REPLACE), LyricsFormat.ENHANCED_LRC) {
            _, text, _ -> if (text == "今日は") today else emptyList()
        }
        val output = result.writeAnnotated(raw, LyricsFormat.ENHANCED_LRC, document)
        assertEquals(raw.replace("[00:01.00]v2:old", "[00:01.000]v2:<00:01.000>kyō <00:02.000>wa<00:03.000>"), output)
        val stale = raw.replace("今日", "明日")
        assertEquals(stale, result.writeAnnotated(stale, LyricsFormat.ENHANCED_LRC, document))
    }

    @Test
    fun replacementKeepsTranslationsWhenReadingFollowsTranslation() {
        val raw = """
            [00:01.00]今日は
            [00:01.00]今天
            [00:01.00]kyō wa
            [00:02.00]今日は
            [00:02.00]kyō wa
            [00:02.00]今天
        """.trimIndent()
        val source = PlainLrcParser.parse(raw)
        val options = enabled.copy(policy = AnnotationPolicy.REPLACE, japanese = JapaneseReading.HIRAGANA)
        val result = source.annotateLyrics(options, LyricsFormat.PLAIN_LRC) { _, _, _ -> today }
        val output = result.writeAnnotated(raw, LyricsFormat.PLAIN_LRC, source)
        assertEquals(raw.replace(".00]kyō wa", ".000]きょうは"), output)
        assertEquals(listOf("今天", "今天"), result.tracks.single { it.type == LyricsTrackType.Translation }.lines.map { it.text })
        assertEquals(listOf("きょうは", "きょうは"), result.readings().map { it.text })
    }

    @Test
    fun changingScriptReplacesOnlyVerifiedReadingsInTwoColumnLrc() {
        val raw = "[00:01.00]今日は\n[00:01.00]kyō wa\n[00:02.00]今日は\n[00:02.00]今年"
        val document = PlainLrcParser.parse(raw)
        val options = enabled.copy(japanese = JapaneseReading.HIRAGANA)
        assertSame(document, document.annotateLyrics(options, LyricsFormat.PLAIN_LRC) { _, _, _ -> today })
        val result = document.annotateLyrics(options.copy(policy = AnnotationPolicy.REPLACE), LyricsFormat.PLAIN_LRC) {
            _, _, _ -> today
        }
        val output = result.writeAnnotated(raw, LyricsFormat.PLAIN_LRC, document)
        assertEquals("[00:01.00]今日は\n[00:01.000]きょうは\n[00:02.00]今日は\n[00:02.000]きょうは\n[00:02.00]今年", output)
    }

    @Test
    fun replacingOverridesVerifiesPriorReadingsAndKeepsTranslationsOnRepeatedLines() {
        val raw = """
            [00:01.00]宇宙
            [00:01.00]uchū
            [00:02.00]宇宙
            [00:02.00]hoshi
            [00:03.00]宇宙
            [00:03.00]uchū and stars
        """.trimIndent()
        val source = PlainLrcParser.parse(raw)
        val options = enabled.copy(language = AnnotationLanguage.JAPANESE, policy = AnnotationPolicy.REPLACE,
            japaneseOverrides = mapOf("宇宙" to "ほし"), songOverrides = mapOf("宇宙" to "そら"))
        val calls = mutableListOf<String>()
        val result = source.annotateLyrics(options, LyricsFormat.PLAIN_LRC) { _, text, overrides ->
            val reading = overrides[text] ?: "うちゅう"
            calls.add(reading)
            listOf(ReadingToken(0, text.length, text, reading))
        }
        assertEquals(listOf("そら", "ほし", "うちゅう"), calls)
        val expected = """
            [00:01.00]宇宙
            [00:01.000]sora
            [00:02.00]宇宙
            [00:02.000]sora
            [00:03.00]宇宙
            [00:03.000]sora
            [00:03.00]uchū and stars
        """.trimIndent()
        assertEquals(expected, result.writeAnnotated(raw, LyricsFormat.PLAIN_LRC, source))
    }

    @Test
    fun onlyUnverifiedReplacementsWithMatchingOverridesQueryTheBaseDictionary() {
        val raw = "[00:01.00]宇宙\n[00:01.00]uchū"
        val source = PlainLrcParser.parse(raw)
        val options = enabled.copy(language = AnnotationLanguage.JAPANESE, policy = AnnotationPolicy.REPLACE)
        fun apply(config: AnnotationOptions, expectedCalls: Int): String {
            var calls = 0
            val result = source.annotateLyrics(config, LyricsFormat.PLAIN_LRC) { _, text, overrides ->
                calls++
                listOf(ReadingToken(0, 2, text, overrides[text] ?: "うちゅう"))
            }
            assertEquals(expectedCalls, calls)
            return result.writeAnnotated(raw, LyricsFormat.PLAIN_LRC, source)
        }
        val changed = options.copy(songOverrides = mapOf("宇宙" to "そら"))
        val expected = "[00:01.00]宇宙\n[00:01.000]sora"
        assertEquals(expected, apply(changed, 2))
        assertEquals(expected, apply(options.copy(japaneseOverrides = changed.songOverrides), 2))
        apply(changed.copy(policy = AnnotationPolicy.FILL), 1)
        apply(changed.copy(policy = AnnotationPolicy.MISSING), 1)
        apply(options.copy(songOverrides = mapOf("太陽" to "ひ")), 1)
        apply(options.copy(songOverrides = mapOf("宇宙" to "うちゅう")), 1)
    }

    @Test
    fun partialReplacementCannotEraseAnotherVerseSharingTheSameRow() {
        val raw = """
            [00:01.00]今日は
            [00:02.00]ABC
            [00:01.00][00:02.00]old
            [00:01.00][00:02.00]译文
        """.trimIndent()
        val document = PlainLrcParser.parse(raw)
        val result = document.annotateLyrics(enabled.copy(policy = AnnotationPolicy.REPLACE), LyricsFormat.PLAIN_LRC) {
            _, text, _ -> if (text == "今日は") today else emptyList()
        }
        assertEquals(raw, result.writeAnnotated(raw, LyricsFormat.PLAIN_LRC, document))
    }

    @Test
    fun supplementaryCharactersAndUnknownTextPreserveTheirBoundaries() {
        val raw = "[lang:yue]\n[00:01.00]𠮷[00:02.00]AB42[00:03.00]日[00:04.00]"
        val source = VerbatimLrcParser.parse(raw)
        val result = source.annotateLyrics(enabled, LyricsFormat.VERBATIM_LRC) { _, _, _ -> listOf(
            ReadingToken(0, 2, "𠮷", "gat1"),
            ReadingToken(2, 4, "AB", null),
            ReadingToken(4, 6, "42", null),
            ReadingToken(6, 7, "日", "jat6")
        ) }
        val generated = result.readings().single()
        assertEquals("gat1 AB42 jat6", generated.visibleText())
        assertEquals(listOf(1000L, 2000L, 3000L), generated.words.map { it.startMs })
    }

    @Test
    fun replacingMixedTtmlHonorsBothTheStyleAndOutputLayer() {
        val base = EnhancedLrcParser.parse("[00:01.00]<00:01.00>鼓<00:01.12>動<00:02.03>\n[00:03.00]お茶")
        fun apply(doc: LyricsDocument, options: AnnotationOptions) =
            doc.annotateLyrics(options, LyricsFormat.TTML) { _, text, _ ->
                listOf(ReadingToken(0, 2, text, if (text == "お茶") "オチャ" else "コドウ"))
            }
        val kana = enabled.copy(output = AnnotationOutput.BOTH, japanese = JapaneseReading.HIRAGANA)
        val existing = TtmlParser.parse(TtmlWriter.write(apply(base, kana)))
        assertSame(existing, apply(existing, enabled.copy(output = AnnotationOutput.BOTH)))
        val replace = enabled.copy(policy = AnnotationPolicy.REPLACE)
        for (output in AnnotationOutput.entries) {
            val result = TtmlParser.parse(TtmlWriter.write(apply(existing, replace.copy(output = output))))
            val ruby = result.tracks.first().lines.flatMap { it.words }.flatMap { it.ruby }.map { it.text }
            val lines = result.tracks.filter { it.type == LyricsTrackType.Romanization }.flatMap { it.lines }
            assertEquals(if (output == AnnotationOutput.LINE) emptyList() else listOf("ko", "dō", "o", "cha"), ruby)
            assertEquals(if (output == AnnotationOutput.RUBY) emptyList() else listOf("kodō", "ocha"),
                lines.map { it.visibleText() })
            assertEquals(listOf("鼓動", "お茶"), result.tracks.first().lines.map { it.visibleText() })
        }
    }

    @Test
    fun romajiCoversOkuriganaInsideOneTimedWordAndUnknownKana() {
        val source = EnhancedLrcParser.parse("[00:01.00]<00:01.00>食べる<00:02.00>カナ<00:03.00>")
        val result = source.annotateLyrics(enabled.copy(output = AnnotationOutput.BOTH), LyricsFormat.TTML) { _, _, _ ->
            listOf(ReadingToken(0, 3, "食べる", "タベル"), ReadingToken(3, 5, "カナ", null))
        }
        assertEquals(listOf("ta be ru", "ka na"),
            result.tracks.first().lines.single().words.map { it.ruby.single().text })
        assertEquals("taberu kana", result.readings().single().visibleText())
    }

    @Test
    fun replaceConvertsExistingRubyEvenWhenDictionaryCannotSplitTheWord() {
        val words = listOf(
            LyricsDocumentWord(1000, 1400, "今", listOf(LyricsDocumentRubySyllable(1000, 1400, "きょ"))),
            LyricsDocumentWord(1400, 1800, "日", listOf(LyricsDocumentRubySyllable(1400, 1800, "う"))),
            LyricsDocumentWord(1800, 2000, "は"),
        )
        val line = LyricsDocumentLine(startMs = 1000, endMs = 2000, words = words)
        val doc = LyricsDocument(tracks = listOf(LyricsTrack(LyricsTrackType.Original, lines = listOf(line))))
        val options = enabled.copy(policy = AnnotationPolicy.REPLACE, output = AnnotationOutput.RUBY)
        val annotated = doc.annotateLyrics(options, LyricsFormat.TTML) { _, _, _ -> today }
        val ruby = annotated.tracks.single().lines.single().words.flatMap { it.ruby }
        assertEquals(listOf("kyo", "u", "wa"), ruby.map { it.text })
        assertEquals(listOf(1000L, 1400L, 1800L), ruby.map { it.startMs })
    }

    @Test
    fun replacingKanaOnlyLineDoesNotLeaveTheOldStyleInPlace() {
        val raw = "[00:01.00]かな\n[00:01.00]kana\n[00:01.00]假名"
        val document = PlainLrcParser.parse(raw)
        val options = enabled.copy(policy = AnnotationPolicy.REPLACE, japanese = JapaneseReading.HIRAGANA)
        val annotated = document.annotateLyrics(options, LyricsFormat.PLAIN_LRC) { _, _, _ ->
            listOf(ReadingToken(0, 2, "かな", "カナ"))
        }
        assertEquals("かな", annotated.readings().single().text)
    }

    @Test
    fun fillingMixedRomajiPreservesAuthoredRubyAndSeparatelyTimedKana() {
        val first = LyricsDocumentWord(1000, 1199, "食", listOf(LyricsDocumentRubySyllable(1000, 1199, "ta")))
        val words = listOf(first, LyricsDocumentWord(1200, 1475, "べ"), LyricsDocumentWord(1480, 1690, "る"),
            LyricsDocumentWord(1690, 1700, " "), LyricsDocumentWord(1700, 2000, "カナ"))
        val original = LyricsDocumentLine(startMs = 1000, endMs = 2000, words = words)
        val doc = LyricsDocument(tracks = listOf(LyricsTrack(LyricsTrackType.Original, lines = listOf(original))))
        fun annotate(source: LyricsDocument, policy: AnnotationPolicy) = source.annotateLyrics(
            enabled.copy(policy = policy, output = AnnotationOutput.RUBY), LyricsFormat.TTML
        ) { _, _, _ -> listOf(
            ReadingToken(0, 3, "食べる", "タベル"), ReadingToken(3, 4, " ", null), ReadingToken(4, 6, "カナ", null)
        ) }
        assertSame(doc, annotate(doc, AnnotationPolicy.MISSING))
        val filled = annotate(doc, AnnotationPolicy.FILL)
        assertSame(first, filled.tracks.single().lines.single().words.first())
        val reread = TtmlParser.parse(TtmlWriter.write(filled))
        val result = reread.tracks.single().lines.single().words
        assertEquals(words.map { Triple(it.text, it.startMs, it.endMs) },
            result.map { Triple(it.text, it.startMs, it.endMs) })
        assertEquals(listOf("ta", "be", "ru", null, "ka na"), result.map { it.ruby.singleOrNull()?.text })
        assertSame(reread, annotate(reread, AnnotationPolicy.FILL))
    }

    @Test
    fun groupedJyutpingReusesAuthoredSyllableTimingWhenReplacing() {
        val syllables = listOf(LyricsDocumentRubySyllable(1000, 1130, "old1"),
            LyricsDocumentRubySyllable(1140, 2000, "old2"))
        val word = LyricsDocumentWord(1000, 2000, "𠮷日", syllables)
        val original = LyricsDocumentLine(startMs = 1000, endMs = 2000, words = listOf(word))
        val doc = LyricsDocument(tracks = listOf(LyricsTrack(LyricsTrackType.Original, lines = listOf(original))))
        fun annotate(source: LyricsDocument, policy: AnnotationPolicy) = source.annotateLyrics(
            enabled.copy(policy = policy, output = AnnotationOutput.RUBY), LyricsFormat.TTML, "yue"
        ) { _, _, _ -> listOf(ReadingToken(0, 3, "𠮷日", "gat1 jat6")) }
        assertSame(doc, annotate(doc, AnnotationPolicy.FILL))
        val container = "tts:ruby=\"container\""
        val xml = TtmlWriter.write(doc).replace(container, "$container begin=\"1s\" end=\"2s\"")
        val result = annotate(TtmlParser.parse(xml), AnnotationPolicy.REPLACE)
        val reread = TtmlParser.parse(TtmlWriter.write(result))
        val words = reread.tracks.single().lines.single().words
        assertEquals(listOf("𠮷", "日"), words.map { it.text })
        assertEquals(listOf(syllables.first().copy(text = "gat1"), syllables.last().copy(text = "jat6")),
            words.map { it.ruby.single() })
        assertSame(reread, annotate(reread, AnnotationPolicy.REPLACE))
        val identified = TtmlParser.parse(xml.replace(container, "$container xml:id=\"base\""))
        val kept = TtmlWriter.write(annotate(identified, AnnotationPolicy.REPLACE))
        assertTrue(kept.contains("xml:id=\"base\""))
        assertEquals("𠮷日", TtmlParser.parse(kept).tracks.single().lines.single().words.single().text)
    }

    @Test
    fun punctuationAndUntranslatedLatinDoNotBlockLaterJyutping() {
        val source = VerbatimLrcParser.parse("[00:01.00]卅！[00:01.20]ABC[00:01.70]銀[00:02.10]行[00:02.50]")
        val result = source.annotateLyrics(enabled.copy(output = AnnotationOutput.RUBY), LyricsFormat.TTML, "yue") {
            _, _, _ -> listOf(ReadingToken(0, 1, "卅", "saa1 aa6"), ReadingToken(1, 2, "！", null),
                ReadingToken(2, 5, "ABC", null), ReadingToken(5, 7, "銀行", "ngan4 hong4"))
        }
        val words = TtmlParser.parse(TtmlWriter.write(result)).tracks.single().lines.single().words
        assertEquals(listOf("卅！", "ABC", "銀", "行"), words.map { it.text })
        assertEquals(listOf("saa1 aa6", null, "ngan4", "hong4"), words.map { it.ruby.singleOrNull()?.text })
    }

    @Test
    fun joinedSoundsFollowTheFirstKanaWithoutChangingTheNextTimestamp() {
        val source = VerbatimLrcParser.parse("[00:01.00]ち[00:01.12]ゃ[00:01.30]ん[00:01.40]と[00:02.00]")
        val result = source.annotateLyrics(enabled.copy(output = AnnotationOutput.RUBY), LyricsFormat.TTML) { _, _, _ ->
            listOf(ReadingToken(0, 4, "ちゃんと", "チャント"))
        }
        val words = TtmlParser.parse(TtmlWriter.write(result)).tracks.single().lines.single().words
        assertEquals(listOf("cha", null, "n", "to"), words.map { it.ruby.singleOrNull()?.text })
        assertEquals(listOf(1000L, 1120L, 1300L, 1400L), words.map { it.startMs })
        assertEquals(listOf(1120L, 1300L, 1400L, 2000L), words.map { it.endMs })
    }

    @Test
    fun lineTimedKanaWithoutDictionaryHitsCanStillUseRuby() {
        val source = PlainLrcParser.parse("[00:01.00]キャラ！")
        val result = source.annotateLyrics(enabled.copy(output = AnnotationOutput.RUBY), LyricsFormat.TTML) { _, _, _ ->
            listOf(ReadingToken(0, 3, "キャラ", null), ReadingToken(3, 4, "！", null))
        }
        val words = TtmlParser.parse(TtmlWriter.write(result)).tracks.single().lines.single().words
        assertEquals(listOf("キャ", "ラ", "！"), words.map { it.text })
        assertEquals(listOf("kya", "ra", null), words.map { it.ruby.singleOrNull()?.text })
    }

    @Test
    fun replacingRomajiWithFuriganaClearsRomanLettersOnKanaEvenOnKanaOnlyLines() {
        val input = VerbatimLrcParser.parse(
            "[00:01.00]お[00:01.23]茶[00:02.00]\n[00:03.00]か[00:03.32]な[00:04.00]"
        )
        fun apply(source: LyricsDocument, style: JapaneseReading): LyricsDocument {
            val options = enabled.copy(output = AnnotationOutput.RUBY, policy = AnnotationPolicy.REPLACE, japanese = style)
            val result = source.annotateLyrics(options, LyricsFormat.TTML) { _, text, _ ->
                listOf(ReadingToken(0, 2, text, if (text == "お茶") "オチャ" else "カナ"))
            }
            return TtmlParser.parse(TtmlWriter.write(result))
        }
        val romaji = apply(input, JapaneseReading.ROMAJI)
        val kana = apply(romaji, JapaneseReading.HIRAGANA)
        val words = kana.tracks.single().lines.flatMap { it.words }
        assertEquals(listOf("お", "茶", "か", "な"), words.map { it.text })
        assertEquals(listOf(null, "ちゃ", null, null), words.map { it.ruby.singleOrNull()?.text })
        val restored = apply(kana, JapaneseReading.ROMAJI)
        assertEquals(listOf("o", "cha", "ka", "na"),
            restored.tracks.single().lines.flatMap { it.words }.map { it.ruby.single().text })
    }

    @Test
    fun partialRubyCannotReplaceACompleteExistingReadingLine() {
        val original = VerbatimLrcParser.parse(
            "[00:01.00]今[00:01.30]日[00:01.55]は[00:01.65]雨[00:02.00]"
        )
        fun apply(source: LyricsDocument, output: AnnotationOutput) = source.annotateLyrics(
            enabled.copy(policy = AnnotationPolicy.REPLACE, output = output), LyricsFormat.TTML
        ) { _, _, _ -> today + ReadingToken(3, 4, "雨", "アメ") }
        val withLine = apply(original, AnnotationOutput.LINE)
        val result = apply(withLine, AnnotationOutput.RUBY)
        assertEquals("kyō wa ame", result.readings().single().visibleText())
        assertEquals(listOf("wa", "ame"), result.tracks.first().lines.single().words.flatMap { it.ruby }.map { it.text })
    }

    @Test
    fun fillingAnAuthoredCounterNeverCombinesTheTwoDifferentNumberReadings() {
        val words = listOf(LyricsDocumentWord(1000, 1200, "1"),
            LyricsDocumentWord(1200, 1500, "人", listOf(LyricsDocumentRubySyllable(1200, 1500, "nin"))))
        val line = LyricsDocumentLine(startMs = 1000, endMs = 1500, words = words)
        val doc = LyricsDocument(tracks = listOf(LyricsTrack(LyricsTrackType.Original, lines = listOf(line))))
        fun labels(policy: AnnotationPolicy) = doc.annotateLyrics(
            enabled.copy(policy = policy, output = AnnotationOutput.RUBY), LyricsFormat.TTML, "ja"
        ) { _, _, _ -> listOf(ReadingToken(0, 2, "1人", "ヒトリ")) }
            .tracks.single().lines.single().words.map { it.ruby.single().text }
        assertEquals(listOf("ichi", "nin"), labels(AnnotationPolicy.FILL))
        assertEquals(listOf("hito", "ri"), labels(AnnotationPolicy.REPLACE))
    }

    @Test
    fun dictionaryMissKeepsCompleteReadingsAndOnlyFillsMissingRuby() {
        fun check(language: String, suffix: String, known: String, reading: String, expected: String) {
            val original = VerbatimLrcParser.parse("[00:01.00]𠮷[00:01.40]$suffix[00:02.00]")
            fun apply(source: LyricsDocument, output: AnnotationOutput, first: String? = null) =
                source.annotateLyrics(enabled.copy(policy = AnnotationPolicy.REPLACE, output = output),
                    LyricsFormat.TTML, language) { _, _, _ ->
                    listOf(ReadingToken(0, 2, "𠮷", first), ReadingToken(2, 3, suffix, reading))
                }
            val withLine = TtmlParser.parse(TtmlWriter.write(apply(original, AnnotationOutput.LINE, known)))
            val withRuby = TtmlParser.parse(TtmlWriter.write(apply(original, AnnotationOutput.RUBY, known)))
            for (output in AnnotationOutput.entries) {
                val result = TtmlParser.parse(TtmlWriter.write(apply(withLine, output)))
                assertEquals(expected, result.readings().single().visibleText())
                if (output != AnnotationOutput.LINE) {
                    val words = result.tracks.first().lines.single().words
                    assertTrue(words.first().ruby.isEmpty())
                    assertEquals(expected.substringAfter(' '), words.last().ruby.single().text)
                }
                assertSame(withRuby, apply(withRuby, output))
            }
            val fresh = apply(original, AnnotationOutput.RUBY).tracks.single().lines.single().words
            assertEquals(expected.substringAfter(' '), fresh.last().ruby.single().text)
        }
        check("ja", "は", "ヨシ", "ワ", "yoshi wa")
        check("yue", "日", "gat1", "jat6", "gat1 jat6")
    }

    @Test
    fun replacingMixedLatinAndPunctuationStillAllowsChangingLayers() {
        val doc = VerbatimLrcParser.parse("[00:01.00]AB！[00:01.40]日[00:02.00]")
        fun apply(source: LyricsDocument, output: AnnotationOutput) = source.annotateLyrics(
            enabled.copy(policy = AnnotationPolicy.REPLACE, output = output), LyricsFormat.TTML, "yue"
        ) { _, _, _ -> listOf(ReadingToken(0, 3, "AB！", null), ReadingToken(3, 4, "日", "jat6")) }
        val withLine = apply(doc, AnnotationOutput.LINE)
        val withRuby = apply(withLine, AnnotationOutput.RUBY)
        val words = withRuby.tracks.single().lines.single().words
        assertEquals("jat6", words.last().ruby.single().text)
        assertEquals("AB！jat6", apply(withRuby, AnnotationOutput.LINE).readings().single().visibleText())
    }

    @Test
    fun changingToIdenticalKanaLineRetiresRubyWithoutDuplicateSidecar() {
        val doc = VerbatimLrcParser.parse("[00:01.00]か[00:01.20]な[00:02.00]")
        fun apply(source: LyricsDocument, options: AnnotationOptions) =
            source.annotateLyrics(options, LyricsFormat.TTML) { _, _, _ -> listOf(ReadingToken(0, 2, "かな", "カナ")) }
        val romaji = TtmlParser.parse(TtmlWriter.write(apply(doc, enabled.copy(output = AnnotationOutput.RUBY))))
        assertEquals(listOf("ka", "na"), romaji.tracks.single().lines.single().words.map { it.ruby.single().text })
        val options = enabled.copy(policy = AnnotationPolicy.REPLACE, output = AnnotationOutput.LINE,
            japanese = JapaneseReading.HIRAGANA)
        val result = TtmlParser.parse(TtmlWriter.write(apply(romaji, options)))
        val words = result.tracks.single().lines.single().words
        assertTrue(words.all { it.ruby.isEmpty() })
        assertEquals(listOf("か", "な"), words.map { it.text })
        assertEquals(listOf(1000L, 1200L), words.map { it.startMs })
        assertEquals(listOf(1200L, 2000L), words.map { it.endMs })
    }

    @Test
    fun fillingRomajiKeepsKanaTracksAndTheirOriginalWordSpacing() {
        for ((tag, text) in listOf("ja-Hira" to "かな", "ja-Kana" to "カナ")) {
            val original = VerbatimLrcParser.parse(
                "[00:01.00]か[00:01.20]な[00:02.00]\n[00:03.00]か[00:03.20]な[00:04.00]"
            )
            val words = listOf(LyricsDocumentWord(1000, 1200, text.take(1)), LyricsDocumentWord(1200, 2000, text.takeLast(1)))
            val line = LyricsDocumentLine(startMs = 1000, endMs = 2000, words = words)
            val kana = LyricsTrack(LyricsTrackType.Romanization, tag, listOf(line))
            val parsed = TtmlParser.parse(TtmlWriter.write(original.copy(tracks = original.tracks + kana)))
            val filled = parsed.annotateLyrics(enabled.copy(policy = AnnotationPolicy.FILL), LyricsFormat.TTML) { _, _, _ ->
                listOf(ReadingToken(0, 2, "かな", "カナ"))
            }
            val reread = TtmlParser.parse(TtmlWriter.write(filled))
            val tracks = reread.tracks.filter { it.type == LyricsTrackType.Romanization }
            assertEquals(listOf("かな", text, "かな", "kana"),
                reread.writePlainText(defaultLyricsLineOrder, removeEmptyLines = false).lines())
            val firstReading = EnhancedLrcWriter.write(reread).lines()[1]
            assertEquals("[00:01.000]<00:01.000>" + text.first() + "<00:01.200>" + text.last() + "<00:02.000>", firstReading)
            assertEquals("[00:01.000]$text", PlainLrcWriter.write(reread).lines()[1])
            assertEquals(listOf(tag, "ja-Latn"), tracks.map { it.language })
            assertEquals(listOf(text, "kana"), tracks.map { it.lines.single().visibleText() })
            assertEquals(listOf("L1", "L2"), tracks.map { it.lines.single().linkKey })
            assertEquals(listOf(1000L, 1200L), tracks.first().lines.single().words.map { it.startMs })
        }
    }

    private fun LyricsDocument.readings() = tracks.single { it.type == LyricsTrackType.Romanization }.lines
}
