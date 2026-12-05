package com.lonx.lyrico.data.cache

import android.content.Context
import coil3.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File

/** Operate on the application's live caches through their owning libraries. */
class CacheManager(
    private val context: Context,
    private val httpClient: OkHttpClient,
) {
    private val mutex = Mutex()
    private val preferences = context.getSharedPreferences("cache_usage", Context.MODE_PRIVATE)
    private val savedSizes = preferences.all.let { saved ->
        if (CacheCategory.entries.all { saved[it.name] is Long }) {
            CacheCategory.entries.associateWith { (saved.getValue(it.name) as Long).coerceAtLeast(0L) }
        } else emptyMap()
    }
    private val _categorizedCacheSize = MutableStateFlow(savedSizes)
    val categorizedCacheSize = _categorizedCacheSize.asStateFlow()

    suspend fun getCategorizedCacheSize(): Map<CacheCategory, Long> = withContext(Dispatchers.IO) {
        mutex.withLock { readAndPublishSizes() }
    }

    private fun readAndPublishSizes(): Map<CacheCategory, Long> {
        val sizes = CacheCategory.entries.associateWith { category ->
            when (category) {
                CacheCategory.EXTERNAL -> context.externalCacheDirs.filterNotNull().distinct()
                    .sumOf { it.folderSize() }
                CacheCategory.OTHER -> CacheDirectories.otherFiles(context.cacheDir).sumOf { it.length() }
                else -> CacheDirectories.directories(context.cacheDir, category).sumOf { it.folderSize() }
            }
        }
        _categorizedCacheSize.value = sizes
        preferences.edit().apply { sizes.forEach { (category, size) -> putLong(category.name, size) } }.apply()
        return sizes
    }

    suspend fun clearCache(categories: Set<CacheCategory>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            categories.forEach { clearCategory(it) }
            readAndPublishSizes()
        }
    }

    private fun clearCategory(category: CacheCategory) {
        val cutoff = System.currentTimeMillis() - CacheDirectories.SHARE_RETENTION_MS
        when (category) {
            CacheCategory.IMAGE -> {
                context.imageLoader.diskCache?.clear()
                context.imageLoader.memoryCache?.clear()
            }
            CacheCategory.NETWORK -> httpClient.cache?.evictAll()
            CacheCategory.EXTERNAL -> {
                context.externalCacheDirs.filterNotNull().distinct().forEach { CacheDirectories.clearFiles(it, cutoff) }
                return
            }
            CacheCategory.OTHER -> {
                CacheDirectories.otherFiles(context.cacheDir).forEach { CacheDirectories.clearFiles(it, cutoff) }
                return
            }
            else -> Unit
        }
        CacheDirectories.directories(context.cacheDir, category).forEach { directory ->
            // Live journals belong to Coil/OkHttp; old directories have no active owner.
            val live = when (category) {
                CacheCategory.IMAGE -> context.imageLoader.diskCache?.directory?.toFile()
                CacheCategory.NETWORK -> httpClient.cache?.directory
                else -> null
            }
            if (directory.absoluteFile != live?.absoluteFile) {
                CacheDirectories.clearFiles(directory, if (category == CacheCategory.SHARE) cutoff else Long.MAX_VALUE)
            }
        }
    }
}

private fun File.folderSize(): Long = when {
    !exists() -> 0L
    isFile -> length()
    else -> CacheDirectories.files(this).sumOf { it.length() }
}
