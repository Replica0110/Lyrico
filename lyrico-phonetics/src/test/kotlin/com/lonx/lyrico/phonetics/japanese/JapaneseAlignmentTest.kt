package com.lonx.lyrico.phonetics.japanese

import com.lonx.lyrico.phonetics.ReadingToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JapaneseAlignmentTest {
    private fun align(text: String, reading: String) =
        ReadingToken(3, 3 + text.length, text, reading).alignKanji()

    @Test
    fun usesWordReadingIncludingDigraphsAndLongVowels() {
        assertEquals(listOf(KanjiReading(3, 4, "こ"), KanjiReading(4, 5, "どう")), align("鼓動", "コドウ"))
        assertEquals(listOf("とう", "きょう"), align("東京", "とうきょう")?.map { it.kana })
        assertEquals(listOf("びょう", "しん"), align("秒針", "ビョウシン")?.map { it.kana })
        assertEquals(listOf("しょう", "び"), align("薔薇", "しょうび")?.map { it.kana })
    }

    @Test
    fun allowsContextualSoundsOnlyWhenTheyMatchTheSuppliedReading() {
        for ((text, expected) in listOf(
            "学校" to listOf("がっ", "こう"),
            "一杯" to listOf("いっ", "ぱい"),
            "歯車" to listOf("は", "ぐるま"),
            "日々" to listOf("ひ", "び"),
            "人々" to listOf("ひと", "びと")
        )) {
            assertEquals(text, expected, align(text, expected.joinToString(""))?.map { it.kana })
        }
        assertNull(align("日々", "ひか"))
    }

    @Test
    fun writtenKanaAnchorStemsButGetNoRubyOfTheirOwn() {
        assertEquals(listOf(KanjiReading(3, 4, "と"), KanjiReading(5, 6, "もど")),
            align("取り戻し", "トリモドシ"))
        assertEquals(listOf("と", "ぎ"), align("途切れ", "とぎれ")?.map { it.kana })
        assertEquals(listOf("せ", "お"), align("背負った", "セオッタ")?.map { it.kana })
        assertNull(align("取り戻し", "とるもどし"))
    }

    @Test
    fun compoundVerbsRequireMatchingStemsAndWrittenKana() {
        for ((text, reading, labels) in listOf(
            Triple("着替え", "キガエ", listOf("き", "が")),
            Triple("見過ごし", "ミスゴシ", listOf("み", "す")),
            Triple("出会い", "デアイ", listOf("で", "あ")),
            Triple("見届ける", "ミトドケル", listOf("み", "とど"))
        )) {
            assertEquals(text, labels, align(text, reading)?.map { it.kana })
        }
        assertNull(align("見過ごし", "ミスガシ"))
        assertNull(align("着替え", "キマエ"))
    }

    @Test
    fun rejectsIndivisibleWordsUnknownsAndAmbiguousKanaAnchors() {
        assertNull(align("今日", "キョウ"))
        assertNull(align("大人", "オトナ"))
        assertNull(align("宇宙", "そら"))
        assertNull(align("𠮷野", "よしの"))
        assertNull(align("甲の乙", "あのいのう"))
        assertNull(align("山".repeat(100), "やま".repeat(100)))
    }
}
