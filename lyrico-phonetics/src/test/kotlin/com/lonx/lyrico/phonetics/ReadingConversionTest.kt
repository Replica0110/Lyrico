package com.lonx.lyrico.phonetics

import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingConversionTest {
    @Test
    fun kanaFoldsVoicingAndHalfWidthWithoutChangingOtherCharacters() {
        assertEquals("がっつ Ａ１!ゔぃ", toHiragana("ｶﾞｯﾂ Ａ１!ヴィ"))
        assertEquals("ガッツ Ａ１!ヴィ", toKatakana("か\u3099っつ Ａ１!ゔぃ"))
        assertEquals("abc 9!𠮷", toRomaji("abc 9!𠮷"))
    }

    @Test
    fun hepburnHandlesGeminationContractionsAndVowels() {
        assertEquals("kyō", toRomaji("キョウ"))
        assertEquals("tōkyō", toRomaji("トーキョー"))
        assertEquals("gakkō", toRomaji("がっこう"))
        assertEquals("matcha", toRomaji("まっちゃ"))
        assertEquals("shin'yō", toRomaji("しんよう"))
        assertEquals("kan'i", toRomaji("かんい"))
        assertEquals("fīringū", toRomaji("フィーリングー"))
        assertEquals("daisuki！", toRomaji("だいすき！"))
        assertEquals("wa e o", toRomaji("ワ エ ヲ"))
        assertEquals("a'！", toRomaji("あっ！"))
        assertEquals("reiwa", ReadingToken(0, 2, "令和", "レイワ", "レーワ").toRomaji())
        assertEquals("wa", ReadingToken(0, 1, "は", "ハ", "ワ").toRomaji())
    }

    @Test
    fun jyutpingTonesAreRemovedAtSyllableEnds() {
        assertEquals("ngan hong, ngo! 26", withoutTones("ngan4 hong4, ngo5! 26"))
        assertEquals("nganhong", withoutTones("ngan4hong4"))
    }
}
