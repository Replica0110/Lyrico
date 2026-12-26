package com.lonx.lyrico.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.UUID

class LegacyDictionaryCleanupTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun removesInstalledCopiesOrphansAndPartialImportsWithoutRecreatingTheDirectory() {
        val directory = folder.newFolder("phonetics")
        for (language in listOf("JAPANESE", "CANTONESE")) {
            val id = UUID.randomUUID()
            File(directory, "$language.active").writeText(id.toString())
            File(directory, "$id.lpd").writeText(language)
        }
        File(directory, "${UUID.randomUUID()}.lpd").writeText("superseded")
        File.createTempFile("download-", ".tmp", directory)

        cleanLegacyDictionaries(folder.root)
        assertFalse(directory.exists())
        cleanLegacyDictionaries(folder.root)
        assertFalse(directory.exists())
    }

    @Test
    fun neverFollowsPointerContentsOrDeletesUnrelatedFiles() {
        val original = folder.newFile("source.lpd").apply { writeText("original") }
        val directory = folder.newFolder("phonetics")
        File(directory, "JAPANESE.active").writeText("../source.lpd")
        val nested = folder.newFolder("phonetics", "other")
        val keep = listOf(
            File(directory, "custom.lpd"),
            File(directory, "other.active"),
            File(directory, "other.tmp"),
            File(nested, "${UUID.randomUUID()}.lpd")
        )
        keep.forEach { it.writeText("keep") }

        cleanLegacyDictionaries(folder.root)
        assertFalse(File(directory, "JAPANESE.active").exists())
        assertEquals("original", original.readText())
        keep.forEach { assertEquals("keep", it.readText()) }
    }
}
