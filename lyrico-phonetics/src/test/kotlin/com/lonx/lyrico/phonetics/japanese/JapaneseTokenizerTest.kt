package com.lonx.lyrico.phonetics.japanese

import com.lonx.lyrico.phonetics.PhoneticEngine
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.ReadingToken
import com.lonx.lyrico.phonetics.dictionary.Word
import com.lonx.lyrico.phonetics.dictionary.dictionaryBytes
import com.lonx.lyrico.phonetics.dictionary.openEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class JapaneseTokenizerTest {
    @Test
    fun bundledParticlesKeepWrittenKanaAndRomanizeTheirPronunciation() {
        val engine = PhoneticEngine.bundled(PhoneticLanguage.JAPANESE)
        for ((phrase, kana, latin) in listOf(
            Triple("今日は", "ハ", "wa"), Triple("学校へ", "ヘ", "e"), Triple("本を", "ヲ", "o")
        )) {
            val particle = engine.annotate(phrase).last()
            assertEquals(phrase, kana, particle.reading)
            assertEquals(phrase, latin, particle.toRomaji())
        }
    }

    @Test
    fun bundledCountersUseTheFullNumberAndCalendarContext() {
        val engine = PhoneticEngine.bundled(PhoneticLanguage.JAPANESE)
        for (word in listOf("1人", "１人", "一人")) assertEquals(word, "ヒトリ", engine.annotate(word).single().reading)
        for (word in listOf("2人", "２人", "二人")) assertEquals(word, "フタリ", engine.annotate(word).single().reading)
        for (word in listOf("3人", "11人", "十一人")) assertEquals(word, "ニン", engine.annotate(word).last().reading)
        assertEquals("ジ", engine.annotate("3時").last().reading)
        assertEquals("ネン", engine.annotate("10年").last().reading)
        assertEquals("イチガツ", engine.annotate("1月").single().reading)
        val december = engine.annotate("１２月").single()
        assertEquals(listOf("じゅうに", "がつ"), december.furiganaSegments().map { it.kana })
        assertEquals("ツキ", engine.annotate("月").single().reading)
        assertEquals("7days", engine.annotate("7days").single().surface)
    }

    @Test
    fun unknownVerbsUseOnlyUnambiguousNegativeEndingsWithinTheCurrentOverrideBoundary() {
        val engine = PhoneticEngine.bundled(PhoneticLanguage.JAPANESE)
        val token = engine.annotate("識らず").single()
        assertEquals("シラズ", token.reading)
        assertEquals("し", token.alignKanji()?.single()?.kana)
        assertEquals("シラナイ", engine.annotate("識らない").single().reading)
        assertEquals("ノマナイ", engine.annotate("吞まない").single().reading)
        assertEquals(null, engine.annotate("識").single().reading)
        assertEquals("シキ", engine.annotate("識らず", mapOf("識" to "しき")).first().reading)
        assertEquals("ナシ", engine.annotate("識らず", mapOf("らず" to "なし")).last().reading)
        assertEquals(null, unknownNegativeVerb("行かない", 0, 1, 4))
    }

    @Test
    fun japanesePathDependsOnRightContextAndPronunciation() {
        val engine = openEngine(
            dictionaryBytes(
                Word("僕", "シモベ", right = 1, cost = -20),
                Word("僕", "ボク", right = 2, cost = 10),
                Word("は", "ハ", pronunciation = "ワ", left = 1),
                Word("僕は", "ボクハ"),
                costs = shortArrayOf(0, 0, 0, 0, 0, -80)
            )
        )
        assertEquals(PhoneticLanguage.JAPANESE, engine.language)
        assertEquals("v2", engine.version)
        assertEquals("test", engine.license)
        assertEquals("シモベ", engine.annotate("僕").single().reading)
        assertEquals(
            listOf(ReadingToken(0, 1, "僕", "ボク"), ReadingToken(1, 2, "は", "ハ", "ワ")),
            engine.annotate("僕は")
        )
    }

    @Test
    fun japaneseAccountsForFinalTransitionAndUnknownConnections() {
        val engine = openEngine(
            dictionaryBytes(
                Word("\u0001ALPHA", "*", left = 1),
                Word("\u0001GREEK", "*"),
                Word("月", "ガツ", right = 1, cost = -10),
                Word("月", "ツキ", right = 2),
                costs = shortArrayOf(0, 50, 0, 0, 0, 0)
            )
        )
        assertEquals(1, engine.entryCount)
        assertEquals("ツキ", engine.annotate("月").single().reading)
        val tokens = engine.annotate("月ABC 🎧かな𠮷")
        assertEquals(listOf("月", "ABC", " ", "🎧", "か", "な", "𠮷"), tokens.map { it.surface })
        assertEquals(listOf("ガツ", null, null, null, "カ", "ナ", null), tokens.map { it.reading })
        assertEquals(ReadingToken(9, 11, "𠮷", null), tokens.last())
    }

    @Test
    fun japanesePreservesForeignWordsAndPunctuation() {
        val engine = openEngine(dictionaryBytes(Word("love", "ラブ"), Word(" ", "キゴウ"), Word("！", "キゴウ")))
        val lyrics = "love ！"
        assertEquals(lyrics, engine.annotate(lyrics).joinToString("") { it.toRomaji() })
    }

    @Test
    fun mixedLatinNamesKeepNumbersButJapaneseNumbersCanStillBeRead() {
        val engine = openEngine(dictionaryBytes(Word("7", "ナナ"), Word("日", "ニチ")))
        assertEquals(listOf("7days", " ", "a7b", " ", "nana", "nichi"),
            engine.annotate("7days a7b 7日").map { it.toRomaji() })
    }

    @Test
    fun personCountersUseTheWholeNumberAndRespectExplicitReadings() {
        val engine = openEngine(dictionaryBytes(Word("1", "イチ"), Word("２", "ニ"), Word("人", "ニン"),
            Word("2人", "フタリ"), Word("11", "ジュウイチ")))
        for ((surface, result) in listOf("1人" to "hitori", "２人" to "futari", "2人" to "futari")) {
            val token = engine.annotate(surface).single()
            assertEquals(result, token.toRomaji())
            assertEquals(listOf(result.dropLast(2), "ri"), token.romajiSegments().map { it.text })
            assertEquals("り", token.furiganaSegments().last().kana)
        }
        assertEquals(listOf("jūichi", "nin"), engine.annotate("11人").map { it.toRomaji() })
        assertEquals(listOf("ichi", "nin"), engine.annotate("1人", mapOf("人" to "にん")).map { it.toRomaji() })
        assertEquals(listOf("ichi", "nin"), engine.annotate("1人", mapOf("1" to "いち")).map { it.toRomaji() })
        assertEquals("soro", engine.annotate("1人", mapOf("1人" to "そろ")).single().toRomaji())
    }

    @Test
    fun punctuationStillContributesConnectionCosts() {
        val engine = openEngine(
            dictionaryBytes(
                Word("月", "ガツ", right = 1, cost = -10),
                Word("月", "ツキ", right = 2),
                Word("。", "マル", left = 1),
                costs = shortArrayOf(0, 0, 0, 0, 0, -80)
            )
        )
        assertEquals("ガツ", engine.annotate("月").single().reading)
        assertEquals(listOf("ツキ", null), engine.annotate("月。").map { it.reading })
    }

    @Test
    fun geminationJoinsAdjacentMorphemes() {
        val engine = openEngine(dictionaryBytes(Word("出会っ", "デアッ"), Word("た", "タ")))
        val token = engine.annotate("出会った").single()
        assertEquals(ReadingToken(0, 4, "出会った", "デアッタ"), token)
        assertEquals("deatta", toRomaji(token.reading!!))
    }

    @Test
    fun japaneseSegmentsRetainOffsetsAcrossDictionaryWordsAndUnknownCharacters() {
        val engine = openEngine(
            dictionaryBytes(
                Word("学校", "ガッコウ", pronunciation = "ガッコー"),
                Word("へ", "ヘ", pronunciation = "エ"),
                Word("行っ", "イッ"),
                Word("た", "タ")
            )
        )
        val line = "7days🎧学校へ行った！"
        assertEquals(
            listOf(
                RomajiSegment(7, 8, "gak"),
                RomajiSegment(8, 9, "kō"),
                RomajiSegment(9, 10, "e"),
                RomajiSegment(10, 11, "i"),
                RomajiSegment(11, 12, "t"),
                RomajiSegment(12, 13, "ta")
            ),
            engine.annotate(line).flatMap { it.romajiSegments() }
        )
    }
}
