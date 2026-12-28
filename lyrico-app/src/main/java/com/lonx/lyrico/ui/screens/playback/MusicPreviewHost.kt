package com.lonx.lyrico.ui.screens.playback

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.media3.common.MediaMetadata
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.playback.LocalPlayMusic
import com.lonx.lyrico.ui.playback.PreviewSong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import java.io.ByteArrayOutputStream

@Composable
internal fun MusicPreviewHost(externalEditRequestId: Long, content: @Composable () -> Unit) {
    val model = koinViewModel<MusicPreviewViewModel>()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val play = remember(model, context, messages, keyboard, focus) {
        { song: PreviewSong ->
            focus.clearFocus()
            keyboard?.hide()
            model.play(context, song) { messages.show(it, MessageKind.Error) }
        }
    }
    // 外部编辑请求替换当前编辑页时，同步关闭旧曲目。通知返回不产生新请求。
    var previousEditId by rememberSaveable { mutableLongStateOf(externalEditRequestId) }
    LaunchedEffect(externalEditRequestId) {
        if (previousEditId != externalEditRequestId) model.dismiss()
        previousEditId = externalEditRequestId
    }
    Box(Modifier.fillMaxSize()) {
        val show = model.song != null
        Box(if (show) Modifier.clearAndSetSemantics {} else Modifier) {
            CompositionLocalProvider(LocalPlayMusic provides play, content = content)
        }
        AnimatedVisibility(
            visible = show,
            enter = fadeIn(tween(210)) + slideInVertically(tween(320)) { it / 9 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(190)) { it / 12 },
        ) {
            val song = rememberSheetValue(show, model.song) ?: return@AnimatedVisibility
            key(song.uri) {
                val art by key(song.cover) {
                    produceState<PreviewArtwork?>(null) {
                        value = song.cover?.let { loadPreviewArtwork(context.applicationContext, it) }
                    }
                }
                val metadata = remember(song, art) {
                    MediaMetadata.Builder().setTitle(song.title).setArtist(song.artist)
                        .setAlbumTitle(song.album).apply {
                            art?.jpeg?.let { setArtworkData(it, MediaMetadata.PICTURE_TYPE_FRONT_COVER) }
                        }.build()
                }
                val playback = rememberLyricsPreviewPlayback(
                    show = show, songFileUri = song.uri, durationMs = song.durationMs, metadata = metadata,
                    gain = song.gain,
                )
                BackHandler(enabled = show, onBack = model::dismiss)
                MusicPreviewScreen(
                    song = song,
                    cover = art?.thumbnail,
                    playback = rememberSheetValue(show, playback),
                    timeline = rememberSheetValue(show, model.timeline),
                    lyricsFailed = model.lyricsFailed,
                    initialStyle = LocalUiAppearance.current.playbackLyrics.normalized(),
                    onStyleChange = { style ->
                        model.saveLyricsStyle(style) {
                            messages.show(context.getString(R.string.playback_style_failed), MessageKind.Error)
                        }
                    },
                    onClose = model::dismiss,
                )
            }
        }
    }
}

// 顶栏与媒体通知共用一次封面读取。编辑页传来的草稿封面不能被文件内的旧图替换。
private class PreviewArtwork(val thumbnail: ImageBitmap, val jpeg: ByteArray?)

private suspend fun loadPreviewArtwork(context: Context, model: Any): PreviewArtwork? = withContext(Dispatchers.IO) {
    try {
        val request = ImageRequest.Builder(context).data(model).size(320).allowHardware(false).build()
        val image = context.imageLoader.execute(request).image?.toBitmap() ?: return@withContext null
        val ratio = minOf(1f, 320f / maxOf(image.width, image.height))
        val small = Bitmap.createScaledBitmap(
            image, (image.width * ratio).toInt().coerceAtLeast(1), (image.height * ratio).toInt().coerceAtLeast(1), true,
        )
        val jpeg = ByteArrayOutputStream().use { stream ->
            if (small.compress(Bitmap.CompressFormat.JPEG, 86, stream)) stream.toByteArray() else null
        }
        PreviewArtwork(small.asImageBitmap(), jpeg)
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }
}
