package com.lonx.lyrico.data.lyrics

import android.content.Context
import android.net.Uri
import com.lonx.lyrico.R
import com.lonx.lyrico.platform.storage.SafDocuments
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

/** 每次导入独立建索引，同目录的歌曲共用一次查询，不缓存歌词正文。 */
internal class LyricsFileIndex(private val context: Context) {
    private val lock = Mutex()
    private val folders = mutableMapOf<Uri, Map<String, List<Uri>>>()

    suspend fun find(audioUri: Uri, fileName: String, sourceTreeUri: Uri?): List<Uri> = lock.withLock {
        val folder = folders[sourceTreeUri ?: audioUri] ?: loadFolder(audioUri, sourceTreeUri)
        folder[LyricsFileNames.audioBaseName(fileName).lowercase()].orEmpty()
    }

    private suspend fun loadFolder(audioUri: Uri, sourceTreeUri: Uri?): Map<String, List<Uri>> {
        val rows = if (sourceTreeUri != null) {
            SafDocuments.children(context, sourceTreeUri, requireComplete = true)
        } else {
            SafDocuments.findParentDocumentId(context, audioUri)?.let { parentId ->
                SafDocuments.children(context, audioUri, parentId, requireComplete = true)
            }
        } ?: throw IOException(context.getString(R.string.batch_lyrics_folder_unavailable))

        currentCoroutineContext().ensureActive()
        val files = mutableMapOf<String, MutableList<Uri>>()
        for (row in rows) {
            if (row.isDirectory) continue
            val baseName = LyricsFileNames.importBaseName(row.displayName) ?: continue
            files.getOrPut(baseName.lowercase()) { mutableListOf() }.add(row.uri)
        }
        if (sourceTreeUri != null) {
            folders[sourceTreeUri] = files
        } else {
            // 部分文档提供方只能遍历授权树来找父目录，记住同级文件以免逐首重复遍历。
            for (row in rows) {
                if (!row.isDirectory) folders[row.uri] = files
            }
        }
        return files
    }
}
