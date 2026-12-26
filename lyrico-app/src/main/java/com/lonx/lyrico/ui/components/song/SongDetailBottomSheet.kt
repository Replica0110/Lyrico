package com.lonx.lyrico.ui.components.song

import android.content.ClipData
import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.BuildConfig
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.theme.LocalUiEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun SongDetailBottomSheet(
    show: Boolean,
    song: SongListRow,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val clipboardManager = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val dateFormat = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    }
    val copiedMessage = stringResource(R.string.msg_copied_to_clipboard)
    val copyToClipboard: (String) -> Unit = { text ->
        coroutineScope.launch {
            val clipData = ClipData.newPlainText("copy detail", text)
            val clipEntry = ClipEntry(clipData)
            clipboardManager.setClipEntry(clipEntry)
            messages.copied(copiedMessage)
        }
    }

    val rows: List<Pair<String, String?>> = buildList {
        add(stringResource(R.string.label_album) to song.album)
        add(stringResource(R.string.label_year) to song.date)
        add(stringResource(R.string.label_genre) to song.genre)
        add(stringResource(R.string.label_track_number) to song.trackerNumber)
        add(
            stringResource(R.string.label_duration) to if (song.durationMilliseconds > 0) {
                val min = song.durationMilliseconds / 60000
                val sec = (song.durationMilliseconds % 60000) / 1000
                String.format("%d:%02d", min, sec)
            } else null
        )
        add(stringResource(R.string.label_bitrate) to if (song.bitrate > 0) "${song.bitrate} kbps" else null)
        add(stringResource(R.string.label_sample_rate) to if (song.sampleRate > 0) "${song.sampleRate} Hz" else null)
        add(stringResource(R.string.label_channels) to if (song.channels > 0) "${song.channels}" else null)
        add(
            stringResource(R.string.label_date_added) to if (song.fileAdded > 0) {
                dateFormat.format(Date(song.fileAdded))
            } else null
        )
        add(
            stringResource(R.string.label_date_modified) to if (song.fileLastModified > 0) {
                dateFormat.format(Date(song.fileLastModified))
            } else null
        )
        add(stringResource(R.string.label_file_path) to song.filePath)
        add(
            stringResource(R.string.label_file_size) to if (song.fileSize > 0) {
                Formatter.formatFileSize(context, song.fileSize)
            } else null
        )
        if (BuildConfig.DEBUG) {
            add("文件URI" to song.uri)
            add("文件ID" to song.id.toString())
            add("文件名" to song.fileName)
        }
    }

    val title = song.title.takeIf { !it.isNullOrBlank() } ?: song.fileName
    val artist = song.artist.takeIf { !it.isNullOrBlank() } ?: stringResource(R.string.unknown_artist)

    when (LocalUiEngine.current) {
        UiEngine.SALT -> SongDetailBottomSheetSalt(
            show = show,
            song = song,
            title = title,
            artist = artist,
            rows = rows,
            onDismissRequest = onDismissRequest,
            onCopy = copyToClipboard,
        )
        UiEngine.MIUIX -> SongDetailBottomSheetMiuix(
            show = show,
            song = song,
            title = title,
            artist = artist,
            rows = rows,
            onDismissRequest = onDismissRequest,
            onCopy = copyToClipboard,
        )
    }
}
