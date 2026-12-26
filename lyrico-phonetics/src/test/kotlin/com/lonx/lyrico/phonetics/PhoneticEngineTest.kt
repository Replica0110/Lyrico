package com.lonx.lyrico.phonetics

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PhoneticEngineTest {
    @get:Rule
    val files = TemporaryFolder()

    @Test
    fun japanesePathDependsOnRightContextAndPronunciation() {
        val engine = open(
            dictionary(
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
        val engine = open(
            dictionary(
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
        val engine = open(dictionary(Word("love", "ラブ"), Word(" ", "キゴウ"), Word("！", "キゴウ")))
        val lyrics = "love ！"
        assertEquals(lyrics, engine.annotate(lyrics).joinToString("") { it.toRomaji() })
    }

    @Test
    fun mixedLatinNamesKeepNumbersButJapaneseNumbersCanStillBeRead() {
        val engine = open(dictionary(Word("7", "ナナ"), Word("日", "ニチ")))
        assertEquals(listOf("7days", " ", "a7b", " ", "nana", "nichi"),
            engine.annotate("7days a7b 7日").map { it.toRomaji() })
    }

    @Test
    fun personCountersUseTheWholeNumberAndRespectExplicitReadings() {
        val engine = open(dictionary(Word("1", "イチ"), Word("２", "ニ"), Word("人", "ニン"),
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
        val engine = open(
            dictionary(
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
        val engine = open(dictionary(Word("出会っ", "デアッ"), Word("た", "タ")))
        val token = engine.annotate("出会った").single()
        assertEquals(ReadingToken(0, 4, "出会った", "デアッタ"), token)
        assertEquals("deatta", toRomaji(token.reading!!))
    }

    @Test
    fun japaneseSegmentsRetainOffsetsAcrossDictionaryWordsAndUnknownCharacters() {
        val engine = open(
            dictionary(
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

    @Test
    fun overridesCannotBeSwallowedByLongerEntries() {
        val engine = open(
            dictionary(
                Word("青い宇宙", "アオイウチュウ", cost = -100),
                Word("青い", "アオイ"),
                Word("宇宙", "ウチュウ")
            )
        )
        val tokens = engine.annotate("青い宇宙", mapOf("宇" to "う", "宇宙" to "そら", "" to "の"))
        assertEquals(listOf("アオイ", "ソラ"), tokens.map { it.reading })
        assertEquals("アオイウチュウ", engine.annotate("青い宇宙").single().reading)
    }

    @Test
    fun cantoneseUsesLongestPhraseAndSplitsByCodePoint() {
        val engine = open(
            dictionary(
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
    fun bytePlanesAndSharedColumnsPreservePronunciationAndPathCosts() {
        val pool = "は\u0000月\u0000ハ\u0000ワ\u0000ガツ\u0000ツキ\u0000".encodeToByteArray()
        val data = ByteBuffer.allocate(256).order(ByteOrder.LITTLE_ENDIAN)
        data.put("LPD2".encodeToByteArray()).putInt(1).putInt(2).putInt(4)
        data.putInt(2).putInt(3).putInt(2).putInt(3).putInt(pool.size).putInt(0)
        data.put("v2test".encodeToByteArray())
        data.put(byteArrayOf(0, 4, 0, 0, 0, 0, 0, 0)) // key offsets
        data.put(byteArrayOf(0, 1, 0, 0, 0, 0)) // first candidate
        val readingOffset = data.position()
        data.put(byteArrayOf(8, 16, 23, 0, 0, 0, 0, 0, 0, -128, 0, 0))
        data.putShort(1).putShort(0).putShort(0)
        data.putShort(0).putShort(1).putShort(-10)
        data.putShort(0).putShort(2).putShort(0)
        val columns = data.position()
        data.putInt(2).putShort(0).putShort(0).putShort(1)
        data.putShort(0).putShort(0).putShort(0).putShort(-50)
        data.put(pool)
        val bytes = data.array().copyOf(data.position()).apply { reseal() }
        val engine = open(bytes)
        assertEquals("LPD2", engine.format)
        assertEquals(2, engine.entryCount)
        assertEquals("ガツ", engine.annotate("月").single().reading)
        assertEquals(listOf("tsuki", "wa"), engine.annotate("月は").map { it.toRomaji() })
        assertRejected(bytes.clone().also { it[columns + 4] = 2; it.reseal() })
        assertRejected(bytes.clone().also { it[readingOffset + 11] = -128; it.reseal() })
        assertRejected(bytes.clone().also { it[columns] = 3; it.reseal() })
    }

    @Test
    fun poolValidationHandlesSplitUtf8AndRejectsAnIncompleteTail() {
        // The key and its NUL take four bytes, leaving one byte of a kana at the 8 KiB cut.
        val reading = "ア".repeat(4096)
        val bytes = dictionary(Word("日", reading))
        assertEquals(reading, open(bytes).annotate("日").single().reading)
        assertRejected(bytes.clone().apply {
            this[lastIndex - 1] = 0
            reseal()
        })
    }

    @Test
    fun invalidMappingsFailBeforeUse() {
        val bytes = dictionary(Word("日", "ニチ"))
        assertRejected(bytes.copyOf(bytes.size - 1))
        assertRejected(bytes.clone().also { it[3] = '1'.code.toByte() })
        assertRejected(bytes.clone().also { it[36]++ })
        assertRejected(bytes.clone().also { it[16] = 127 })
        assertRejected(dictionary(Word("日", "ニチ", left = 2)))
        assertRejected(dictionary(Word("異", "ア".repeat(4097))))
        assertRejected(dictionary(*Array(513) { Word("同", "ドウ") }))
        assertRejected(bytes.clone().also { it[46]++; it.reseal() })
        assertRejected(bytes.clone().also { it[it.lastIndex]++; it.reseal() })
        assertRejected(bytes.clone().also { it[it.lastIndex - 1] = -1; it.reseal() })
    }

    private fun assertRejected(bytes: ByteArray) {
        assertThrows(IllegalArgumentException::class.java) { open(bytes) }
    }

    private fun open(bytes: ByteArray) = PhoneticEngine.open(files.newFile().apply { writeBytes(bytes) })
}

private data class Word(
    val key: String,
    val reading: String,
    val pronunciation: String? = null,
    val left: Int = 0,
    val right: Int = 0,
    val cost: Int = 0
)

private fun dictionary(
    vararg words: Word,
    language: Int = 1,
    costs: ShortArray = shortArrayOf(0)
): ByteArray {
    val pool = ByteArrayOutputStream()
    fun intern(value: String): Int = pool.size().also {
        pool.write(value.encodeToByteArray())
        pool.write(0)
    }

    val groups = words.groupBy { it.key }.toSortedMap()
    val keys = groups.keys.map(::intern)
    val firstRecords = mutableListOf<Int>()
    val readings = mutableListOf<Int>()
    val connections = ByteBuffer.allocate(if (language == 1) words.size * 6 else 0).order(ByteOrder.LITTLE_ENDIAN)
    for (entries in groups.values) {
        firstRecords.add(readings.size)
        for (word in entries) {
            val offset = intern(word.reading)
            readings.add(if (word.pronunciation == null) offset else {
                intern(word.pronunciation)
                offset or Int.MIN_VALUE
            })
            if (language == 1) {
                connections.putShort(word.left.toShort()).putShort(word.right.toShort()).putShort(word.cost.toShort())
            }
        }
    }

    val columns = if (costs.size == 1) 1 else 3
    val size = 46 + keys.size * 7 + readings.size * 4 + connections.capacity() +
        4 + columns * 2 + costs.size * 2 + pool.size()
    val output = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
    fun planes(values: List<Int>, width: Int) {
        repeat(width) { plane -> values.forEach { output.put((it ushr (8 * plane)).toByte()) } }
    }
    output.put("LPD2".encodeToByteArray()).putInt(language).putInt(2).putInt(4)
    output.putInt(groups.size).putInt(words.size).putInt(costs.size / columns).putInt(columns)
    output.putInt(pool.size()).putInt(0)
    output.put("v2test".encodeToByteArray())
    planes(keys, 4)
    planes(firstRecords, 3)
    planes(readings, 4)
    output.put(connections.array()).putInt(columns)
    repeat(columns) { output.putShort(it.toShort()) }
    costs.forEach(output::putShort)
    output.put(pool.toByteArray())
    return output.array().apply { reseal() }
}

private fun ByteArray.reseal() {
    val crc = CRC32().apply { update(this@reseal, 40, size - 40) }
    ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN).putInt(36, crc.value.toInt())
}
