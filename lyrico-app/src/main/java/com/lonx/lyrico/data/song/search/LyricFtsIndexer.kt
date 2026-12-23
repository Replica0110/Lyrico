package com.lonx.lyrico.data.song.search

import androidx.room.withTransaction
import com.lonx.lyrico.data.db.LyricoDatabase
import com.lonx.lyrico.data.db.dao.SongLyricsForFts
import com.lonx.lyrico.domain.lyrics.LyricsSearchTextExtractor
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal object LyricFtsIndexer {
    private const val BATCH_SIZE = 32
    private const val INSERT_LINE =
        "INSERT INTO song_lyric_lines_fts(songUri, lineIndex, lineText, indexedText) VALUES(?, ?, ?, ?)"

    fun buildQuery(raw: String): String? {
        val tokens = raw.toFtsIndexText().toFtsQueryTokens()
        if (tokens.isEmpty()) return null

        return if (tokens.all { it.isCjkSearchToken() }) {
            "\"${tokens.joinToString(" ")}\""
        } else {
            tokens.joinToString(" ") { token -> "${token.escapeFtsQueryToken()}*" }
        }
    }

    suspend fun indexPending(database: LyricoDatabase, onProgress: (Int, Int) -> Unit) {
        val dao = database.songDao()
        // FTS4 的 songUri 没有普通索引。同一事务内确定本轮 ID 并一次清理旧行，避免每批全表扫描。
        // 待处理行不会命中搜索，取消后仍可按空标记续建。后来新增的任务由下一次通知处理。
        val ids = database.withTransaction {
            val pending = dao.pendingLyricIds()
            if (pending.isNotEmpty()) dao.deletePendingLyricFts()
            pending
        }
        if (ids.isEmpty()) return
        onProgress(0, ids.size)
        var completed = 0
        for (batch in ids.chunked(BATCH_SIZE)) {
            var pending = batch
            while (pending.isNotEmpty()) {
                val documents = dao.getPendingLyrics(pending).map { row ->
                    currentCoroutineContext().ensureActive()
                    prepare(row)
                }
                if (documents.isEmpty()) break
                // 重命名只改歌曲 URI，不一定触发歌词表通知。本批直接重读发生冲突的歌曲。
                pending = publish(database, documents)
            }
            completed += batch.size
            onProgress(completed, ids.size)
        }
    }

    private suspend fun publish(database: LyricoDatabase, documents: List<Document>): List<Long> =
        database.withTransaction {
            val dao = database.songDao()
            val retry = mutableListOf<Long>()
            val context = currentCoroutineContext()
            database.openHelper.writableDatabase.compileStatement(INSERT_LINE).use { statement ->
                for (document in documents) {
                    val row = document.row
                    if (dao.publishLyricSearchText(row.id, row.uri, row.lyrics, document.text) == 0) {
                        retry += row.id
                        continue
                    }
                    statement.bindString(1, row.uri)
                    document.lines.forEachIndexed { index, line ->
                        context.ensureActive()
                        statement.bindLong(2, index.toLong())
                        statement.bindString(3, line)
                        statement.bindString(4, document.tokens[index])
                        statement.executeInsert()
                    }
                }
            }
            retry
        }

    internal class Document(
        val row: SongLyricsForFts,
        val lines: List<String>,
    ) {
        val text = lines.joinToString("\n")
        val tokens = lines.map { it.toFtsIndexText() }
    }

    internal fun prepare(row: SongLyricsForFts) = Document(row, lyricLines(row.lyrics, row.lyricSearchText))

    private fun lyricLines(lyrics: String?, lyricSearchText: String?): List<String> {
        // An empty index marks lyrics that contained no searchable lines after processing.
        if (lyricSearchText == "") return emptyList()
        if (lyricSearchText == null) return LyricsSearchTextExtractor.extractLines(lyrics)
        val searchTextLines = lyricSearchText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toList()

        return (searchTextLines + LyricsSearchTextExtractor.extractLines(lyrics))
            .distinct()
    }
}

private val spaces = Regex("\\s+")
private val separators = Regex("[^\\p{L}\\p{Nd}]+")

private fun String.toFtsIndexText(): String {
    return buildString {
        for (ch in this@toFtsIndexText) {
            if (ch.isCjkSearchChar()) {
                append(' ')
                append(ch)
                append(' ')
            } else {
                append(ch)
            }
        }
    }.replace(spaces, " ").trim()
}

private fun String.toFtsQueryTokens(): List<String> {
    return split(spaces)
        .flatMap { token ->
            token.split(separators)
        }
        .map { it.trim() }
        .filter { it.isNotBlank() }
}

private fun String.escapeFtsQueryToken(): String {
    return replace("\"", "\"\"")
}

private fun String.isCjkSearchToken(): Boolean {
    return length == 1 && first().isCjkSearchChar()
}

private fun Char.isCjkSearchChar(): Boolean {
    val code = code
    return code in 0x3400..0x4DBF ||
        code in 0x4E00..0x9FFF ||
        code in 0xF900..0xFAFF ||
        code in 0x3040..0x30FF ||
        code in 0xAC00..0xD7AF
}
