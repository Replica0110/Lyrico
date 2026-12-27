package com.lonx.lyrico.phonetics

import com.lonx.lyrico.phonetics.dictionary.Word
import com.lonx.lyrico.phonetics.dictionary.dictionaryBytes
import com.lonx.lyrico.phonetics.dictionary.openEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class PhoneticEngineTest {
    @Test
    fun validatesKanaAndOneTonedSyllablePerCodePoint() {
        assertEquals("そら", normalizeReading(PhoneticLanguage.JAPANESE, "宇宙", " そら "))
        assertEquals("スーパー", normalizeReading(PhoneticLanguage.JAPANESE, "超", "スーパー"))
        assertNull(normalizeReading(PhoneticLanguage.JAPANESE, "宇宙", "sora"))
        assertNull(normalizeReading(PhoneticLanguage.JAPANESE, " ", "そら"))
        assertEquals("ngan4 hong4", normalizeReading(PhoneticLanguage.CANTONESE, "銀行", " NGAN4   hong4 "))
        assertEquals("gat1", normalizeReading(PhoneticLanguage.CANTONESE, "𠮷", "gat1"))
        assertNull(normalizeReading(PhoneticLanguage.CANTONESE, "銀行", "hong4"))
        assertNull(normalizeReading(PhoneticLanguage.CANTONESE, "銀行", "ngan hong"))
        assertNull(normalizeReading(PhoneticLanguage.CANTONESE, "銀行", "ngan4 hong7"))
    }

    @Test
    fun bundledDictionariesWorkWithoutInstallationAndKeepOverridesLocal() {
        val japanese = PhoneticEngine.bundled(PhoneticLanguage.JAPANESE)
        val cantonese = PhoneticEngine.bundled(PhoneticLanguage.CANTONESE)
        assertSame(japanese, PhoneticEngine.bundled(PhoneticLanguage.JAPANESE))
        assertSame(cantonese, PhoneticEngine.bundled(PhoneticLanguage.CANTONESE))
        assertEquals("IPADIC 2.7.0-20070801", japanese.version)
        assertEquals("ToJyutping 3.2.0 r2", cantonese.version)
        assertEquals("ソラ", japanese.annotate("空", mapOf("空" to "そら")).single().reading)
        assertEquals("キョウ", japanese.annotate("今日", mapOf("今日" to "kyou")).single().reading)
        assertEquals("hong4", cantonese.annotate("銀行", mapOf("行" to "hong7")).last().reading)
        assertEquals("haang4", cantonese.annotate("銀行", mapOf(" 行 " to " HAANG4 ")).last().reading)
        assertEquals(323878, japanese.entryCount)
        assertEquals("キョウ", japanese.annotate("今日").single().reading)
        assertEquals(listOf("ngan4", "hong4"), cantonese.annotate("銀行").map { it.reading })
        assertEquals("haang4", cantonese.annotate("銀行", mapOf("行" to "haang4")).last().reading)
        assertEquals("hong4", cantonese.annotate("銀行").last().reading)
    }

    @Test
    fun overridesCannotBeSwallowedByLongerEntries() {
        val engine = openEngine(
            dictionaryBytes(
                Word("青い宇宙", "アオイウチュウ", cost = -100),
                Word("青い", "アオイ"),
                Word("宇宙", "ウチュウ")
            )
        )
        val tokens = engine.annotate("青い宇宙", mapOf("宇" to "う", "宇宙" to "そら", "" to "の"))
        assertEquals(listOf("アオイ", "ソラ"), tokens.map { it.reading })
        assertEquals("アオイウチュウ", engine.annotate("青い宇宙").single().reading)
    }
}
