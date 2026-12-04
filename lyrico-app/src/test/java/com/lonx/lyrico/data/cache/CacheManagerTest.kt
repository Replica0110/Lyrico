package com.lonx.lyrico.data.cache

import android.app.Application
import android.content.ContextWrapper
import java.io.File
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35], application = Application::class)
class CacheManagerTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun restoresLastUsageImmediatelyAndPublishesFreshUsageAfterCleanup() = runBlocking {
        val root = temporaryFolder.newFolder()
        val context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getCacheDir(): File = root
            override fun getExternalCacheDirs(): Array<File> = emptyArray()
        }
        context.getSharedPreferences("cache_usage", Application.MODE_PRIVATE).edit().clear().commit()
        val file = CacheDirectories.directory(root, CacheCategory.PLUGIN).let { directory ->
            directory.mkdirs()
            File(directory, "entry").apply { writeText("cached") }
        }
        val original = CacheManager(context, OkHttpClient())
        assertTrue(original.categorizedCacheSize.value.isEmpty())
        val first = original.getCategorizedCacheSize()
        assertEquals(6L, first[CacheCategory.PLUGIN])

        val reopened = CacheManager(context, OkHttpClient())
        assertEquals(first, reopened.categorizedCacheSize.value)
        file.appendText(" data")
        reopened.getCategorizedCacheSize()
        assertEquals(11L, reopened.categorizedCacheSize.value[CacheCategory.PLUGIN])

        reopened.clearCache(setOf(CacheCategory.PLUGIN))
        assertEquals(0L, reopened.categorizedCacheSize.value[CacheCategory.PLUGIN])
        assertEquals(reopened.categorizedCacheSize.value,
            CacheManager(context, OkHttpClient()).categorizedCacheSize.value)
    }

    @Test
    fun clearsOnlySelectedCategoriesAndKeepsActiveDownloads() = runBlocking {
        val root = temporaryFolder.newFolder()
        val context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getCacheDir(): File = root
        }
        val manager = CacheManager(context, OkHttpClient())
        val pluginEntries = CacheDirectories.directories(root, CacheCategory.PLUGIN).map { directory ->
            directory.mkdirs()
            File(directory, "entry").apply { writeText("plugin") }
        }
        val image = CacheDirectories.directory(root, CacheCategory.IMAGE).let { directory ->
            directory.mkdirs()
            File(directory, "image").apply { writeText("image") }
        }
        val active = CacheDirectories.createTemporary(root, CacheCategory.DOWNLOAD, "active-", ".zip")
        val abandoned = File(active.parentFile, "abandoned.zip").apply { writeText("download") }
        try {
            manager.clearCache(emptySet())
            assertTrue(pluginEntries.all { it.exists() })
            assertTrue(abandoned.exists())

            manager.clearCache(setOf(CacheCategory.PLUGIN, CacheCategory.DOWNLOAD))
            assertTrue(pluginEntries.none { it.exists() })
            assertFalse(abandoned.exists())
            assertTrue(image.exists())
            assertTrue(active.exists())

            manager.clearCache(setOf(CacheCategory.PLUGIN, CacheCategory.DOWNLOAD))
            assertTrue(image.exists())
            assertTrue(active.exists())
        } finally {
            CacheDirectories.release(active)
        }
    }
}
