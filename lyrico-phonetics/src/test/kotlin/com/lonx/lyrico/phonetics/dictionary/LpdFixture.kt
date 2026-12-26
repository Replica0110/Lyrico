package com.lonx.lyrico.phonetics.dictionary

import com.lonx.lyrico.phonetics.PhoneticEngine
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

internal fun openEngine(bytes: ByteArray) = PhoneticEngine(LpdDictionary(bytes))

internal data class Word(
    val key: String,
    val reading: String,
    val pronunciation: String? = null,
    val left: Int = 0,
    val right: Int = 0,
    val cost: Int = 0
)

internal fun dictionaryBytes(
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

internal fun ByteArray.reseal() {
    val crc = CRC32().apply { update(this@reseal, 40, size - 40) }
    ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN).putInt(36, crc.value.toInt())
}
