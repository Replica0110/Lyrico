package com.lonx.lyrico.phonetics.cantonese

import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.phonetics.ReadingToken
import com.lonx.lyrico.phonetics.dictionary.Word
import com.lonx.lyrico.phonetics.dictionary.dictionaryBytes
import com.lonx.lyrico.phonetics.dictionary.openEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class CantoneseReadingTest {
    @Test
    fun cantoneseUsesLongestPhraseAndSplitsByCodePoint() {
        val engine = openEngine(
            dictionaryBytes(
                Word("T恤", "ti1 seot1"),
                Word("卅", "saa1 aa6"),
                Word("銀", "ngan4"),
                Word("行", "haang4"),
                Word("行", "hong4"),
                Word("銀行", "ngan4 hong4"),
                Word("𠮷", "gat1"),
                language = 2
            )
        )
        assertEquals(PhoneticLanguage.CANTONESE, engine.language)
        val text = "𠮷銀行 行!"
        val tokens = engine.annotate(text)
        assertEquals(text, tokens.joinToString("") { it.surface })
        assertEquals(listOf("gat1", "ngan4", "hong4", null, "haang4", null), tokens.map { it.reading })
        assertEquals(ReadingToken(0, 2, "𠮷", "gat1"), tokens.first())
        assertEquals("haang4", engine.annotate("銀行", mapOf("行" to "haang4")).last().reading)
        assertEquals("hong4", engine.annotate("銀行", mapOf("銀行" to "one")).last().reading)
        val overridden = engine.annotate("銀行行", mapOf("銀行" to "ngan4 hong4"))
        assertEquals(listOf("銀行", "銀行", null), overridden.map { it.overrideWord })
        assertEquals("saa1 aa6", engine.annotate("卅").single().reading)
        assertEquals(listOf(null, "ti1", "seot1"), engine.annotate("ABT恤").map { it.reading })
        assertEquals(emptyList<ReadingToken>(), engine.annotate(""))
    }

    @Test
    fun jyutpingTonesAreRemovedAtSyllableEnds() {
        assertEquals("ngan hong, ngo! 26", withoutTones("ngan4 hong4, ngo5! 26"))
        assertEquals("nganhong", withoutTones("ngan4hong4"))
    }
}
