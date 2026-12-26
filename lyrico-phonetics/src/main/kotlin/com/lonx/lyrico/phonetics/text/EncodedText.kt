package com.lonx.lyrico.phonetics.text

/** Keys are byte-sorted, while lyric offsets and public token ranges are UTF-16. */
internal class EncodedText(val text: String) {
    val bytes = text.encodeToByteArray()
    val offsets = IntArray(text.length + 1)

    init {
        var cursor = 0
        for (index in bytes.indices) {
            if ((bytes[index].toInt() and 0xc0) != 0x80) {
                offsets[cursor] = index
                cursor = advance(cursor)
            }
        }
        offsets[text.length] = bytes.size
    }

    fun advance(cursor: Int): Int = cursor + Character.charCount(text.codePointAt(cursor))
}
