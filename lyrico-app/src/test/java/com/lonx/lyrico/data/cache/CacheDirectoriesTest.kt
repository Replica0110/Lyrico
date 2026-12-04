package com.lonx.lyrico.data.cache

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CacheDirectoriesTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun otherFilesExcludeNestedCategoriesAndLegacyDirectories() {
        val root = temporaryFolder.newFolder()
        CacheCategory.entries.filter { it != CacheCategory.OTHER && it != CacheCategory.EXTERNAL }
            .forEach { category ->
                CacheDirectories.directories(root, category).forEach { directory ->
                    directory.mkdirs()
                    File(directory, "entry").writeText("cache")
                }
            }
        val other = File(root, "unclassified.tmp").apply { writeText("other") }
        val nested = File(root, "temporary/unknown/entry").apply { parentFile!!.mkdirs(); writeText("other") }
        assertEquals(setOf(other, nested), CacheDirectories.otherFiles(root).toSet())
    }

    @Test
    fun cleanupPreservesActiveDownloadsAndDirectoryForWriters() {
        val root = temporaryFolder.newFolder()
        val active = CacheDirectories.createTemporary(root, CacheCategory.DOWNLOAD, "download-", ".zip")
        val directory = active.parentFile!!
        val abandoned = File(directory, "abandoned.zip").apply { writeText("stale") }
        try {
            CacheDirectories.clearFiles(directory)
            assertTrue(active.exists())
            assertFalse(abandoned.exists())
            assertTrue(directory.isDirectory)
        } finally {
            CacheDirectories.release(active)
        }
        assertFalse(active.exists())
    }

    @Test
    fun cleanupKeepsRecentSharesAndDeletesExpiredFilesOnly() {
        val root = temporaryFolder.newFolder()
        val cutoff = System.currentTimeMillis() - CacheDirectories.SHARE_RETENTION_MS
        val recent = File(root, "recent").apply { writeText("shared") }
        val expired = File(root, "expired").apply { writeText("old"); setLastModified(cutoff - 5000) }
        CacheDirectories.clearFiles(root, cutoff)
        assertTrue(recent.exists())
        assertFalse(expired.exists())
    }

    @Test
    fun clearingOneCategoryLeavesOthersAndUserFilesUntouched() {
        val parent = temporaryFolder.newFolder()
        val root = File(parent, "cache").apply { mkdirs() }
        val plugin = CacheDirectories.directory(root, CacheCategory.PLUGIN).apply { mkdirs() }
        val audio = CacheDirectories.directory(root, CacheCategory.AUDIO).apply { mkdirs() }
        val cache = File(plugin, "entry").apply { writeText("plugin") }
        val sound = File(audio, "entry").apply { writeText("audio") }
        val installed = File(parent, "files/plugins/source.js").apply { parentFile!!.mkdirs(); writeText("installed") }
        CacheDirectories.directories(root, CacheCategory.PLUGIN).forEach { CacheDirectories.clearFiles(it) }
        assertFalse(cache.exists())
        assertTrue(sound.exists())
        assertTrue(installed.exists())
    }
}
