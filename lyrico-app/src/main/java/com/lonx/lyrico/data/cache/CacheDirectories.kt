package com.lonx.lyrico.data.cache

import java.io.File
import java.io.IOException

/** All disposable files live below cacheDir; installed plugins and user data stay in filesDir. */
internal object CacheDirectories {
    private val paths = mapOf(
        CacheCategory.IMAGE to "images",
        CacheCategory.NETWORK to "network",
        CacheCategory.PLUGIN to "plugins/data",
        CacheCategory.AUDIO to "temporary/audio",
        CacheCategory.DOWNLOAD to "temporary/downloads",
        CacheCategory.SHARE to "temporary/shares",
    )
    private val legacyPaths = mapOf(
        CacheCategory.IMAGE to listOf("image_cache"),
        CacheCategory.NETWORK to listOf("http_cache"),
        CacheCategory.PLUGIN to listOf("plugin_cache"),
        CacheCategory.AUDIO to listOf("external-audio-read-cache"),
        CacheCategory.DOWNLOAD to listOf("plugin_downloads"),
        CacheCategory.SHARE to listOf("image-shares", "diagnostic-reports"),
    )
    private val activeFiles = mutableSetOf<File>()
    const val SHARE_RETENTION_MS = 24 * 60 * 60 * 1000L

    fun directory(root: File, category: CacheCategory): File = File(root, paths.getValue(category))

    fun directories(root: File, category: CacheCategory): List<File> =
        listOf(directory(root, category)) + legacyPaths.getValue(category).map { File(root, it) }

    /** Creation and registration are atomic with respect to manual cleanup. */
    @Synchronized
    fun createTemporary(root: File, category: CacheCategory, prefix: String, suffix: String): File {
        val directory = directory(root, category).apply { mkdirs() }
        return File.createTempFile(prefix, suffix, directory).also { activeFiles += it.absoluteFile }
    }

    @Synchronized
    fun release(file: File): Boolean {
        return try {
            !file.exists() || file.delete()
        } finally {
            activeFiles -= file.absoluteFile
        }
    }

    /** Keep directory containers intact so concurrent writers can continue to use them. */
    @Synchronized
    fun clearFiles(directory: File, olderThan: Long = Long.MAX_VALUE) {
        if (!directory.exists()) return
        files(directory).forEach { file ->
            if (file.absoluteFile !in activeFiles && file.lastModified() < olderThan && !file.delete()) {
                throw IOException("Unable to delete ${file.name}")
            }
        }
    }

    fun otherFiles(root: File): List<File> {
        val known = paths.keys.flatMap { directories(root, it) }.map { it.absoluteFile }.toSet()
        return root.walkTopDown().onEnter { it.absoluteFile !in known && !it.isLink() }
            .filter { it.isFile && !it.isLink() }.toList()
    }

    fun files(directory: File): Sequence<File> = directory.walkTopDown()
        .onEnter { !it.isLink() }.filter { it.isFile && !it.isLink() }

    private fun File.isLink(): Boolean = parentFile?.let { canonicalFile != File(it.canonicalFile, name) } ?: false
}
