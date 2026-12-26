package com.lonx.lyrico.phonetics.japanese

import com.lonx.lyrico.phonetics.ReadingToken
import org.junit.Assert.assertEquals
import org.junit.Test

class RomajiSegmentTest {
    private fun token(word: String, reading: String?, spoken: String? = null) =
        ReadingToken(3, 3 + word.length, word, reading, spoken)

    private fun checkSplit(token: ReadingToken, vararg expected: Pair<String, String>) {
        val segments = token.romajiSegments()
        val actual = segments.map {
            token.surface.substring(it.start - token.start, it.endExclusive - token.start) to it.text
        }
        assertEquals(token.surface, expected.toList(), actual)
        assertEquals(token.surface, actual.joinToString("") { it.first })
        assertEquals(token.toRomaji(), actual.joinToString("") { it.second })
    }

    @Test
    fun attachesLiteralKanaAndKanjiAtTheirOriginalPositions() {
        checkSplit(token("お茶", "オチャ"), "お" to "o", "茶" to "cha")
        checkSplit(token("食べる", "タベル"), "食" to "ta", "べ" to "be", "る" to "ru")
        checkSplit(token("取り戻し", "トリモドシ"), "取" to "to", "り" to "ri", "戻" to "modo", "し" to "shi")
        checkSplit(token("なんもない", "ナンモナイ"), "な" to "na", "ん" to "n", "も" to "mo", "な" to "na", "い" to "i")
        checkSplit(token("しんよう", "シンヨウ"), "し" to "shi", "ん" to "n'", "よう" to "yō")
    }

    @Test
    fun sharesWordContextAcrossGeminationBoundaries() {
        checkSplit(token("学校", "ガッコウ", "ガッコー"), "学" to "gak", "校" to "kō")
        checkSplit(token("一杯", "イッパイ"), "一" to "ip", "杯" to "pai")
        checkSplit(token("背負った", "セオッタ"), "背" to "se", "負" to "o", "っ" to "t", "た" to "ta")
        checkSplit(token("出会った", "デアッタ"), "出" to "de", "会" to "a", "っ" to "t", "た" to "ta")
        checkSplit(token("まっちゃ", "マッチャ"), "ま" to "ma", "っ" to "t", "ちゃ" to "cha")
        checkSplit(token("あっ", "アッ"), "あっ" to "a'")
        assertEquals(emptyList<RomajiSegment>(), token("っ", "ッ").romajiSegments())
    }

    @Test
    fun followsSpokenParticlesAndKeepsUnbreakableVowelsAndDigraphs() {
        checkSplit(token("は", "ハ", "ワ"), "は" to "wa")
        checkSplit(token("へ", "ヘ", "エ"), "へ" to "e")
        checkSplit(token("を", "ヲ", "オ"), "を" to "o")
        checkSplit(token("令和", "レイワ", "レーワ"), "令" to "rei", "和" to "wa")
        checkSplit(token("きょうは", "キョウハ", "キョーワ"), "きょう" to "kyō", "は" to "wa")
        checkSplit(token("フィーリング", "フィーリング"), "フィー" to "fī", "リ" to "ri", "ン" to "n", "グ" to "gu")
    }

    @Test
    fun spellsOutLongVowelsOnlyWhenTheBaseHasItsOwnTime() {
        assertEquals(listOf("da", "ro", "u"), token("だろう", "ダロウ", "ダロー")
            .romajiSegments(setOf(4, 5)).map { it.text })
        assertEquals(listOf("yu", "u"), token("言う", "ユウ", "ユー")
            .romajiSegments(setOf(4)).map { it.text })
        assertEquals(listOf("su", "to", "o", "ri", "i"), token("ストーリー", "ストーリー")
            .romajiSegments(setOf(4, 5, 6, 7)).map { it.text })
        assertEquals(listOf("ko", "dō"), token("鼓動", "コドウ")
            .romajiSegments(setOf(4)).map { it.text })
        assertEquals(listOf("kyo", "u"), token("きょう", "キョウ")
            .romajiSegments(setOf(4, 5)).map { it.text })
    }

    @Test
    fun calendarDigitsSplitOnlyAtTimedBoundariesWithTheExpectedReading() {
        val cuts = setOf(4, 5)
        for ((word, units, latin) in listOf(
            Triple("11月", "いち", "ichi"), Triple("１１月", "いち", "ichi"),
            Triple("12月", "に", "ni"), Triple("１２月", "に", "ni")
        )) {
            val month = token(word, "じゅう${units}がつ")
            assertEquals(listOf("じゅう$units", "がつ"), month.alignKanji()?.map { it.kana })
            assertEquals(listOf("jū$latin", "gatsu"), month.romajiSegments(setOf(5)).map { it.text })
            assertEquals(listOf("じゅう", units, "がつ"), month.furiganaSegments(cuts).map { it.kana })
            assertEquals(
                listOf(RomajiSegment(3, 4, "jū"), RomajiSegment(4, 5, latin), RomajiSegment(5, 6, "gatsu")),
                month.romajiSegments(cuts)
            )
        }
        for (month in listOf(token("10月", "ジュウガツ"), token("１２月", "ジュウイチガツ"))) {
            assertEquals(month.furiganaSegments(), month.furiganaSegments(cuts))
            assertEquals(month.romajiSegments(), month.romajiSegments(cuts))
        }
    }

    @Test
    fun retainsAbsoluteOffsetsThroughNormalizationAndUnresolvedReadings() {
        checkSplit(token("ｶﾞｯﾂ", "ガッツ"), "ｶﾞ" to "ga", "ｯ" to "t", "ﾂ" to "tsu")
        checkSplit(token("か\u3099き", "ガキ"), "か\u3099" to "ga", "き" to "ki")
        checkSplit(token("𠮷野", "ヨシノ"), "𠮷野" to "yoshino")
        checkSplit(token("今日も", "キョウモ"), "今日" to "kyō", "も" to "mo")
        checkSplit(token("宇宙", "そら"), "宇宙" to "sora")
        checkSplit(token("大人", "オトナ"), "大人" to "otona")
    }

    @Test
    fun timedCharactersDisambiguateOnlySimpleOneMoraPerKanjiReadings() {
        val why = token("何故", "ナゼ")
        checkSplit(why, "何故" to "naze")
        assertEquals(listOf("な", "ぜ"), why.furiganaSegments(setOf(4)).map { it.kana })
        assertEquals(listOf("う", "ま"), token("上手く", "ウマク").furiganaSegments(setOf(4, 5)).map { it.kana })
        assertEquals(
            listOf(RomajiSegment(3, 4, "na"), RomajiSegment(4, 5, "ze")),
            why.romajiSegments(setOf(4))
        )
        assertEquals(
            listOf(RomajiSegment(3, 4, "u"), RomajiSegment(4, 5, "ma"), RomajiSegment(5, 6, "ku")),
            token("上手く", "ウマク").romajiSegments(setOf(4, 5))
        )
        assertEquals(
            listOf(RomajiSegment(3, 5, "yo"), RomajiSegment(5, 6, "mi")),
            token("𠮷野", "よみ").romajiSegments(setOf(5))
        )
        for ((word, reading) in listOf(
            "今日" to "きょう", "大人" to "おとな", "甲乙" to "こう", "甲乙" to "きゃ",
            "甲乙" to "あん", "甲乙" to "った", "甲乙丙" to "あいう"
        )) {
            val input = token(word, reading)
            assertEquals(word, input.romajiSegments(), input.romajiSegments(setOf(4)))
        }
    }

    @Test
    fun unrecognizedTokensGetLabelsOnlyForKana() {
        for (word in listOf("7days", "⋯", "𠮷", "ー", "🎧")) {
            assertEquals(word, emptyList<RomajiSegment>(), token(word, null).romajiSegments())
        }
        assertEquals(
            listOf(RomajiSegment(10, 11, "ka"), RomajiSegment(11, 12, "na")),
            token("7days𠮷かな。", null).romajiSegments()
        )
    }
}
