package com.lonx.lyrico.ui.components.song

import android.content.ClipData
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.BuildConfig
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.file.AudioFileInfo
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.SheetItemGroup
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.lonx.lyrico.ui.theme.LocalUiEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
internal fun SongDetailBottomSheet(
    show: Boolean,
    file: AudioFileInfo,
    song: SongListRow? = null,
    onDismissRequest: () -> Unit,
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

    ActionBottomSheet(
        show = show,
        title = if (song == null) stringResource(R.string.file_info) else null,
        enableNestedScroll = false,
        onDismissRequest = onDismissRequest,
    ) {
        val engine = LocalUiEngine.current
        if (song != null) {
            val title = song.title?.takeIf { it.isNotBlank() } ?: file.fileName
            val artist = song.artist?.takeIf { it.isNotBlank() } ?: stringResource(R.string.unknown_artist)
            when (engine) {
                UiEngine.SALT -> SongDetailHeaderSalt(song, title, artist)
                UiEngine.MIUIX -> SongDetailHeaderMiuix(song, title, artist)
            }
        }

        val size = file.fileSize.takeIf { it > 0 }?.let { Formatter.formatFileSize(context, it) }
        val properties = buildList {
            if (song == null) {
                if (size != null) add(stringResource(R.string.label_file_size) to size)
                val format = file.fileName.substringAfterLast('.', "").uppercase(Locale.ROOT)
                if (format.isNotBlank()) add(stringResource(R.string.label_audio_format) to format)
            }
            if (file.durationMilliseconds > 0) {
                val seconds = file.durationMilliseconds / 1000
                add(stringResource(R.string.label_duration) to String.format("%d:%02d", seconds / 60, seconds % 60))
            }
            if (file.bitrate > 0) add(stringResource(R.string.label_bitrate) to "${file.bitrate} kbps")
            if (file.sampleRate > 0) add(stringResource(R.string.label_sample_rate) to "${file.sampleRate} Hz")
            if (file.channels > 0) {
                val channels = when {
                    song == null && file.channels == 1 -> stringResource(R.string.channel_mono)
                    song == null && file.channels == 2 -> stringResource(R.string.channel_stereo)
                    else -> file.channels.toString()
                }
                add(stringResource(R.string.label_channels) to channels)
            }
            if (song != null && song.fileAdded > 0) {
                add(stringResource(R.string.label_date_added) to dateFormat.format(Date(song.fileAdded)))
            }
            if (file.fileLastModified > 0) {
                add(stringResource(R.string.label_date_modified) to dateFormat.format(Date(file.fileLastModified)))
            }
        }
        val copyableRows = buildList<Pair<String, String>> {
            fun row(label: Int, value: String?) {
                if (!value.isNullOrBlank()) add(context.getString(label) to value)
            }
            if (song == null) {
                row(R.string.search_type_filename, file.fileName)
            } else {
                row(R.string.label_album, song.album)
                row(R.string.label_year, song.date)
                row(R.string.label_genre, song.genre)
                row(R.string.label_track_number, song.trackerNumber)
                addAll(properties)
            }
            row(R.string.label_file_path, file.filePath)
            if (song != null) {
                row(R.string.label_file_size, size)
                if (BuildConfig.DEBUG) {
                    add("文件URI" to song.uri)
                    add("文件ID" to song.id.toString())
                    row(R.string.search_type_filename, file.fileName)
                }
            }
        }
        if (copyableRows.isNotEmpty()) {
            SheetItemGroup {
                copyableRows.forEach { (label, value) ->
                    when (engine) {
                        UiEngine.SALT -> SongDetailItemSalt(label, value, copyToClipboard)
                        UiEngine.MIUIX -> SongDetailItemMiuix(label, value, copyToClipboard)
                    }
                }
            }
            if (engine == UiEngine.MIUIX) Spacer(Modifier.height(12.dp))
        } else if (song == null && properties.isEmpty()) {
            AppText(stringResource(R.string.audio_name_unavailable), Modifier.padding(16.dp))
        }
        if (song == null && properties.isNotEmpty()) {
            SheetItemGroup {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    properties.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            AppText(label, Modifier.weight(1f, fill = false).padding(end = 12.dp), tone = AppTextTone.Secondary)
                            AppText(value, Modifier.weight(1.5f, fill = false))
                        }
                    }
                }
            }
        }
    }
}
