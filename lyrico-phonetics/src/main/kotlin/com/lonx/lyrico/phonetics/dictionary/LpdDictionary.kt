package com.lonx.lyrico.phonetics.dictionary

import com.lonx.lyrico.phonetics.PhoneticLanguage
import java.io.DataInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.CharBuffer
import java.util.zip.CRC32
import org.tukaani.xz.SingleXZInputStream
import com.lonx.lyrico.phonetics.text.EncodedText

/** Once decoded, all queries use absolute offsets so workers can share the same buffer. */
internal class LpdDictionary(bytes: ByteArray, packed: Boolean = false) {
    private val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val language: PhoneticLanguage
    val version: String
    val license: String
    val format: String get() = "LPD2"

    // Sorted Japanese indexes begin with the compiler's U+0001 unknown-word categories.
    val entryCount: Int
        get() = if (language == PhoneticLanguage.JAPANESE) {
            keyCount - lowerBound(0, keyCount, depth = 0, value = 2)
        } else keyCount

    private val columnMap: Int
    private val columns: Int
    private val keyCount: Int
    private val recordCount: Int
    private val rightSize: Int
    private val keysStart: Int
    private val recordsStart: Int
    private val connectionsStart: Int
    private val matrixStart: Int
    private val poolStart: Int

    init {
        require(bytes.size >= HEADER_SIZE)
        require(data.getInt(0) == MAGIC) { "Unsupported LPD version" }
        language = when (data.getInt(4)) {
            1 -> PhoneticLanguage.JAPANESE
            2 -> PhoneticLanguage.CANTONESE
            else -> throw IllegalArgumentException("Unsupported LPD language")
        }
        val versionBytes = data.getInt(8)
        val licenseBytes = data.getInt(12)
        keyCount = data.getInt(16)
        recordCount = data.getInt(20)
        val leftSize = data.getInt(24)
        rightSize = data.getInt(28)
        val poolSize = data.getInt(32)
        require(versionBytes in 1..1024 && licenseBytes in 1..1024 * 1024)
        require(keyCount in 1..recordCount && recordCount <= (1 shl 24) && poolSize > 0)
        require(leftSize in 1..65536 && rightSize in 1..65536)
        require(language != PhoneticLanguage.CANTONESE || leftSize == 1 && rightSize == 1)
        keysStart = HEADER_SIZE + versionBytes + licenseBytes
        // Each first-record index fits in 24 bits. Japanese candidates have two IDs and a cost.
        recordsStart = keysStart + keyCount * 7
        connectionsStart = recordsStart + recordCount * 4
        val table = connectionsStart + if (language == PhoneticLanguage.JAPANESE) recordCount * 6 else 0
        require(table + 4 <= data.limit())
        columns = data.getInt(table)
        require(columns in 1..rightSize)
        columnMap = table + 4
        matrixStart = columnMap + rightSize * 2
        val matrixBytes = leftSize.toLong() * columns * Short.SIZE_BYTES
        require(matrixStart + matrixBytes + poolSize == data.limit().toLong()) {
            "Invalid LPD section sizes"
        }
        poolStart = matrixStart + matrixBytes.toInt()

        version = string(HEADER_SIZE, versionBytes)
        license = string(HEADER_SIZE + versionBytes, licenseBytes)
        require(version.isNotBlank() && license.isNotBlank())
        if (packed && language == PhoneticLanguage.JAPANESE) restoreMatrix()
        val checksum = CRC32().apply { update(bytes, HEADER_SIZE, bytes.size - HEADER_SIZE) }
        require(checksum.value.toInt() == data.getInt(36)) { "LPD checksum mismatch" }
        validatePool()
        validateIndex(leftSize)
    }

    /** Undo the two differences in one pass, with the original 16-bit wraparound. */
    private fun restoreMatrix() {
        val rowBytes = columns * Short.SIZE_BYTES
        var delta = 0
        var offset = matrixStart
        while (offset < poolStart) {
            delta += data.getShort(offset)
            val above = if (offset < matrixStart + rowBytes) 0 else data.getShort(offset - rowBytes).toInt()
            data.putShort(offset, (delta + above).toShort())
            offset += Short.SIZE_BYTES
        }
    }

    /**
     * The pool contains NUL-delimited strings. Check the encoding in bounded chunks so that a
     * large dictionary does not require an in-memory copy or a String allocation per entry.
     */
    private fun validatePool() {
        require(data.get(data.limit() - 1).toInt() == 0)
        val input = data.duplicate().apply { position(poolStart) }
        val decoder = Charsets.UTF_8.newDecoder()
        val scratch = CharBuffer.allocate(8192)
        var length = 0
        while (true) {
            // Android ICU copies all remaining bytes of a mapped input on each decode.
            // Extend from the consumed position so a split UTF-8 sequence survives the cut.
            val chunkSize = minOf(scratch.capacity(), data.limit() - input.position())
            input.limit(input.position() + chunkSize)
            val lastChunk = input.limit() == data.limit()
            val result = decoder.decode(input, scratch, lastChunk)
            require(!result.isError) { "Invalid LPD string encoding" }
            for (i in 0 until scratch.position()) {
                length = if (scratch[i] == '\u0000') 0 else length + 1
                require(length <= MAX_STRING_LENGTH) { "Oversized LPD entry" }
            }
            if (lastChunk && result.isUnderflow) break
            scratch.clear()
        }
    }

    private fun validateIndex(leftSize: Int) {
        for (right in 0 until rightSize) require(column(right) < columns)
        require(firstRecord(0) == 0)
        var previous = -1
        for (key in 0 until keyCount) {
            val offset = keyOffset(key)
            checkString(offset)
            if (previous >= 0) {
                var depth = 0
                while (byteAt(previous + depth) != 0 && byteAt(previous + depth) == byteAt(offset + depth)) {
                    depth++
                }
                require(byteAt(previous + depth) < byteAt(offset + depth)) { "Unsorted LPD keys" }
            }
            previous = offset
            val first = firstRecord(key)
            val end = firstRecord(key + 1)
            require(end in (first + 1)..recordCount && end - first <= MAX_CANDIDATES) {
                "Invalid LPD candidate count"
            }
        }
        for (record in 0 until recordCount) {
            checkString(readingOffset(record))
            val pronunciation = pronunciationOffset(record)
            if (pronunciation != -1) checkString(pronunciation)
            require(leftId(record) < leftSize && rightId(record) < rightSize) { "Invalid LPD connection" }
        }
    }

    private fun checkString(offset: Int) {
        require(offset in 0 until data.limit() - poolStart)
        require(offset == 0 || byteAt(offset - 1) == 0)
        require(byteAt(offset) != 0)
    }

    private fun string(address: Int, size: Int): String {
        val bytes = ByteArray(size)
        data.duplicate().apply { position(address) }.get(bytes)
        return bytes.decodeToString(throwOnInvalidSequence = true)
    }

    private fun poolString(offset: Int): String? {
        if (offset == -1) return null
        var end = offset
        while (byteAt(end) != 0) end++
        return string(poolStart + offset, end - offset).takeUnless { it == "*" }
    }

    private fun byteAt(offset: Int): Int = data.get(poolStart + offset).toInt() and 0xff

    // Byte planes group the high bytes of adjacent offsets for better compression
    // while preserving constant-time access without a second copy.
    private fun uint24(start: Int, stride: Int): Int =
        (data.get(start).toInt() and 0xff) or
            ((data.get(start + stride).toInt() and 0xff) shl 8) or
            ((data.get(start + 2 * stride).toInt() and 0xff) shl 16)

    private fun int32(start: Int, stride: Int): Int =
        uint24(start, stride) or (data.get(start + 3 * stride).toInt() shl 24)

    private fun keyOffset(key: Int): Int = int32(keysStart + key, keyCount)

    fun firstRecord(key: Int): Int =
        if (key == keyCount) recordCount else uint24(keysStart + 4 * keyCount + key, keyCount)

    private fun connectionField(record: Int, offset: Int): Int {
        if (language == PhoneticLanguage.CANTONESE) return 0
        return data.getShort(connectionsStart + record * 6 + offset).toInt()
    }

    fun leftId(record: Int): Int = connectionField(record, 0) and 0xffff

    fun rightId(record: Int): Int = connectionField(record, 2) and 0xffff

    fun cost(record: Int): Int = connectionField(record, 4)

    private fun column(right: Int): Int = data.getShort(columnMap + right * 2).toInt() and 0xffff

    fun connection(previousRight: Int, left: Int): Int =
        data.getShort(matrixStart + (left * columns + column(previousRight)) * Short.SIZE_BYTES).toInt()

    private fun readingOffset(record: Int): Int = int32(recordsStart + record, recordCount) and Int.MAX_VALUE

    private fun pronunciationOffset(record: Int): Int {
        val value = int32(recordsStart + record, recordCount)
        if (value >= 0) return -1
        var end = value and Int.MAX_VALUE
        while (byteAt(end) != 0) end++
        return end + 1
    }

    fun reading(record: Int): String? = poolString(readingOffset(record))

    fun pronunciation(record: Int): String? = poolString(pronunciationOffset(record))

    /** At each byte only keys sharing the prefix remain in [low, high). */
    fun match(input: EncodedText, start: Int, end: Int, accept: (end: Int, key: Int) -> Unit) {
        var low = 0
        var high = keyCount
        var cursor = start
        val first = input.offsets[start]
        var nextByte = first
        while (cursor < end && low < high) {
            cursor = input.advance(cursor)
            while (nextByte < input.offsets[cursor]) {
                val value = input.bytes[nextByte].toInt() and 0xff
                if (value == 0) return
                val depth = nextByte - first
                low = lowerBound(low, high, depth, value)
                if (low == high || byteAt(keyOffset(low) + depth) != value) return
                high = lowerBound(low + 1, high, depth, value + 1)
                nextByte++
            }
            if (byteAt(keyOffset(low) + (nextByte - first)) == 0) accept(cursor, low++)
        }
    }

    private fun lowerBound(start: Int, end: Int, depth: Int, value: Int): Int {
        var low = start
        var high = end
        while (low < high) {
            val mid = (low + high) ushr 1
            if (byteAt(keyOffset(mid) + depth) < value) low = mid + 1 else high = mid
        }
        return low
    }

    companion object {
        private const val MAGIC = 0x3244504c // "LPD2", little endian
        private const val HEADER_SIZE = 40
        private const val MAX_STRING_LENGTH = 4096
        private const val MAX_CANDIDATES = 512

        fun bundled(name: String): LpdDictionary {
            val path = "/lyrico/phonetics/$name.lpd.xz"
            val stream = checkNotNull(LpdDictionary::class.java.getResourceAsStream(path)) { "Missing $path" }
            val bytes = stream.use { source ->
                DataInputStream(SingleXZInputStream(source.buffered())).use { input ->
                    val buffer = ByteArray(input.readInt())
                    input.readFully(buffer)
                    check(input.read() == -1) { "Unexpected data after $path" }
                    buffer
                }
            }
            return LpdDictionary(bytes, packed = true)
        }
    }
}
