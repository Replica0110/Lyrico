package com.lonx.lyrico.phonetics.dictionary

import com.lonx.lyrico.phonetics.japanese.toRomaji
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LpdDictionaryTest {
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
        val engine = openEngine(bytes)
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
        val bytes = dictionaryBytes(Word("日", reading))
        assertEquals(reading, openEngine(bytes).annotate("日").single().reading)
        assertRejected(bytes.clone().apply {
            this[lastIndex - 1] = 0
            reseal()
        })
    }

    @Test
    fun invalidMappingsFailBeforeUse() {
        val bytes = dictionaryBytes(Word("日", "ニチ"))
        assertRejected(bytes.copyOf(bytes.size - 1))
        assertRejected(bytes.clone().also { it[3] = '1'.code.toByte() })
        assertRejected(bytes.clone().also { it[36]++ })
        assertRejected(bytes.clone().also { it[16] = 127 })
        assertRejected(dictionaryBytes(Word("日", "ニチ", left = 2)))
        assertRejected(dictionaryBytes(Word("異", "ア".repeat(4097))))
        assertRejected(dictionaryBytes(*Array(513) { Word("同", "ドウ") }))
        assertRejected(bytes.clone().also { it[46]++; it.reseal() })
        assertRejected(bytes.clone().also { it[it.lastIndex]++; it.reseal() })
        assertRejected(bytes.clone().also { it[it.lastIndex - 1] = -1; it.reseal() })
    }

    private fun assertRejected(bytes: ByteArray) {
        assertThrows(IllegalArgumentException::class.java) { openEngine(bytes) }
    }
}
