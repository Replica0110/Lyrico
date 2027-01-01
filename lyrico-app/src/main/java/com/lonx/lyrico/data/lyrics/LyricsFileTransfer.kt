package com.lonx.lyrico.data.lyrics

import android.content.Context
import android.net.Uri
import com.lonx.lyrico.R
import com.lonx.lyrico.platform.storage.SafSiblingFileWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source
import java.io.IOException
import java.nio.charset.CharacterCodingException

/** 单曲编辑和批量任务共用的歌词文件读写。 */
object LyricsFileTransfer {
    private const val MAX_BATCH_BYTES = 2L * 1024 * 1024

    /** 歌词没有通用的 MIME 类型，按 opaque 二进制交给系统选择保存位置。 */
    private const val EXPORT_MIME_TYPE = "application/octet-stream"

    /** 批量写入没有编辑预览，拒绝过大、非 UTF-8 或含空字符的文件。 */
    suspend fun read(context: Context, uri: Uri, forBatch: Boolean = false): String? = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException(context.getString(R.string.msg_import_lyrics_failed))
        input.source().buffer().use { source ->
            if (!forBatch) return@use source.readUtf8()
            if (source.request(MAX_BATCH_BYTES + 1)) {
                throw IOException(context.getString(R.string.batch_lyrics_file_too_large))
            }
            val text = try {
                source.readByteArray().decodeToString(throwOnInvalidSequence = true)
            } catch (error: CharacterCodingException) {
                throw IOException(context.getString(R.string.batch_lyrics_file_invalid), error)
            }
            if ('\u0000' in text) throw IOException(context.getString(R.string.batch_lyrics_file_invalid))
            text.removePrefix("\uFEFF")
        }.takeIf { it.isNotBlank() }
    }

    /** 把歌词写到用户选定的 [destinationUri]。 */
    suspend fun write(context: Context, destinationUri: Uri, lyrics: String) = withContext(Dispatchers.IO) {
        requireNotNull(context.contentResolver.openOutputStream(destinationUri)) {
            "No lyrics output stream: $destinationUri"
        }.use { outputStream ->
            outputStream.write(lyrics.toByteArray(Charsets.UTF_8))
        }
    }

    /** 把歌词写到音频所在目录，文件名沿用 [fileName]。 */
    fun writeNextToAudio(
        context: Context,
        audioUri: Uri,
        fileName: String,
        lyrics: String,
    ): Uri = SafSiblingFileWriter.write(
        context = context,
        sourceDocumentUri = audioUri,
        mimeType = EXPORT_MIME_TYPE,
        fileName = fileName,
        bytes = lyrics.toByteArray(Charsets.UTF_8),
    )
}
