package com.lonx.lyrico.data.lyrics

import com.lonx.lyrico.phonetics.PhoneticLanguage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DictionaryStoreTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun validatesBeforeReplacingAndKeepsLanguagesIndependent() = runBlocking {
        val dir = folder.newFolder()
        val store = DictionaryStore(dir)
        val ja = PhoneticLanguage.JAPANESE
        val yue = PhoneticLanguage.CANTONESE
        val first = dictionary(ja, "one", "キョウ")
        val installed = store.install(first.inputStream())
        assertEquals("one", installed.version)
        assertEquals("LPD2", installed.format)
        assertEquals(1, installed.entryCount)
        assertEquals(first.size.toLong(), installed.size)
        assertEquals("L", installed.license)
        assertEquals(installed, DictionaryStore(dir).installed().single())
        val old = requireNotNull(store.engine(ja))
        val other = dictionary(yue, "two", "gam1 jat6")
        assertEquals(yue, store.install(zip(other).inputStream()).language)
        assertEquals(listOf("gam1", "jat6"), store.engine(yue)?.annotate("今日")?.map { it.reading })
        val corrupted = first.copyOf().apply { this[lastIndex - 1] = 42 }
        val obsolete = first.copyOf().apply { this[3] = '1'.code.toByte() }
        for (invalid in listOf(corrupted, byteArrayOf(1), zip(corrupted), zip(other, first), obsolete, zip(obsolete))) {
            assertTrue(runCatching { store.install(invalid.inputStream()) }.isFailure)
            assertEquals("one", DictionaryStore(dir).engine(ja)?.version)
            assertEquals(2, dir.listFiles()?.count { it.extension == "active" })
            assertEquals(0, dir.listFiles()?.count { it.extension == "tmp" })
        }
        store.install(zip(dictionary(ja, "three", "コンニチ")).inputStream())
        assertEquals("キョウ", old.annotate("今日").single().reading)
        assertEquals("コンニチ", store.engine(ja)?.annotate("今日")?.single()?.reading)
        store.delete(ja)
        assertNull(store.engine(ja))
        assertEquals("two", DictionaryStore(dir).installed().single().version)
    }

    @Test
    fun unsupportedInstalledFormatIsUnavailableUntilReplaced() = runBlocking {
        val dir = folder.newFolder()
        val language = PhoneticLanguage.JAPANESE
        val id = UUID.randomUUID()
        val obsolete = dictionary(language, "old", "キョウ").apply { this[3] = '1'.code.toByte() }
        dir.resolve("$id.lpd").writeBytes(obsolete)
        dir.resolve("${language.name}.active").writeText(id.toString())

        val store = DictionaryStore(dir)
        assertTrue(store.installed().isEmpty())
        assertNull(store.engine(language))
        store.install(dictionary(language, "new", "コンニチ").inputStream())
        assertEquals("new", store.engine(language)?.version)
        assertEquals("new", DictionaryStore(dir).installed().single().version)
    }

    private fun zip(vararg entries: ByteArray): ByteArray = ByteArrayOutputStream().apply {
        ZipOutputStream(this).use { output ->
            entries.forEachIndexed { index, data ->
                output.putNextEntry(ZipEntry("$index.lpd"))
                output.write(data)
                output.closeEntry()
            }
        }
    }.toByteArray()

    private fun dictionary(language: PhoneticLanguage, version: String, reading: String): ByteArray {
        val pool = "今日\u0000$reading\u0000".encodeToByteArray()
        val versionBytes = version.encodeToByteArray()
        val japanese = language == PhoneticLanguage.JAPANESE
        val connectionBytes = if (japanese) 6 else 0
        val body = ByteBuffer.allocate(versionBytes.size + 1 + 7 + 4 + connectionBytes + 8 + pool.size)
            .order(ByteOrder.LITTLE_ENDIAN)
            .put(versionBytes).put('L'.code.toByte())
            .putInt(0).put(ByteArray(3)) // Single key, first candidate at index zero.
            .putInt(7).put(ByteArray(connectionBytes))
            .putInt(1).putShort(0).putShort(0).put(pool).array()
        return ByteBuffer.allocate(40 + body.size).order(ByteOrder.LITTLE_ENDIAN)
            .put("LPD2".encodeToByteArray()).putInt(if (japanese) 1 else 2)
            .putInt(versionBytes.size).putInt(1).putInt(1).putInt(1).putInt(1).putInt(1).putInt(pool.size)
            .putInt(CRC32().apply { update(body) }.value.toInt()).put(body).array()
    }
}
