package com.lonx.lyrico.ui.navigation

import android.os.Parcelable
import androidx.compose.runtime.MutableState
import androidx.lifecycle.ViewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.lonx.lyrico.data.song.search.LyricsSearchResult
import com.lonx.lyrico.ui.playback.PreviewSong
import java.util.UUID
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

// Identity is independent of the arguments so reopening a page never revives a departing editor.
@Serializable
internal data class AppPage(
    val destination: AppDestination,
    val id: String,
    val searchAudio: SearchAudioSnapshot? = null,
) : NavKey {
    constructor(destination: AppDestination, searchAudio: SearchAudioSnapshot? = null) :
        this(destination, UUID.randomUUID().toString(), searchAudio)
}

@Parcelize
internal sealed class EditorResult : Parcelable {
    abstract val editorId: String

    data class Metadata(override val editorId: String, val value: LyricsSearchResult) : EditorResult()
    data class Cover(override val editorId: String, val url: String) : EditorResult()
}

internal fun NavBackStack<AppPage>.popPage() {
    if (size > 1) removeAt(lastIndex)
}

/** 进程恢复后只需音频地址与播放页的基本信息。封面、增益和歌词不进入导航栈。 */
@Serializable
internal data class SearchAudioSnapshot(
    val editorId: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
) {
    constructor(editorId: String, song: PreviewSong) :
        this(editorId, song.uri, song.title, song.artist, song.album, song.durationMs)

    fun toPreviewSong() = PreviewSong(uri, title, artist, album, durationMs, cover = null)
}

/** 导航宿主仍存活时优先使用编辑页传来的封面和增益。 */
internal class SearchAudio : ViewModel() {
    var pageId: String? = null
    var song: PreviewSong? = null
}

/**
 * 转场未结束时点击触发的导航先排队，动画落静止态后执行一次，
 * 避免旧页未退场、新页又进场造成叠页，也不丢点击。
 * 系统返回手势不经此门控；手势提交时作废排队点击。
 */
internal class NavigationGate(
    private val cooldownMs: Long = 500,
    private val nowMs: () -> Long = { System.nanoTime() / 1_000_000 },
) {
    private var lastTransitionMs: Long? = null
    private var pendingAction: (() -> Unit)? = null

    fun tryStartTransition(): Boolean {
        val now = nowMs()
        val last = lastTransitionMs
        if (last != null && now - last < cooldownMs) return false
        lastTransitionMs = now
        return true
    }

    /** 冷却内点击只保留最新意图，重复点击落静止态后只执行一次。 */
    fun queuePending(action: () -> Unit) {
        pendingAction = action
    }

    /** 用户改主意手势返回/硬件返回时，排队点击作废。 */
    fun clearPending() {
        pendingAction = null
    }

    fun markTransition() {
        lastTransitionMs = nowMs()
    }

    /** 转场动画结束、场景落静止态时解除冷却，并执行排队点击。 */
    fun release() {
        lastTransitionMs = null
        val pending = pendingAction
        pendingAction = null
        pending?.invoke()
    }
}

/** Only the current page may change the stack, including during exit animations. */
internal class AppNavigator(
    private val stack: NavBackStack<AppPage>,
    private val page: AppPage,
    private val pendingResult: MutableState<EditorResult?>,
    private val audio: SearchAudio,
    private val gate: NavigationGate = NavigationGate(),
) {
    private val isCurrent get() = stack.lastOrNull() == page

    val searchAudio: PreviewSong?
        get() {
            if (!isCurrent) return null
            val snapshot = page.searchAudio ?: return null
            val parent = stack.getOrNull(stack.lastIndex - 1) ?: return null
            val editor = parent.destination as? EditMetadataDestination ?: return null
            if (parent.id != snapshot.editorId || editor.songFileUri != snapshot.uri) return null
            val song = audio.song ?: return snapshot.toPreviewSong()
            return song.takeIf { audio.pageId == page.id && it.uri == snapshot.uri }
        }

    fun navigate(destination: AppDestination, searchSong: PreviewSong? = null) {
        if (!isCurrent || destination == page.destination) return
        if (!gate.tryStartTransition()) {
            // 转场中点击不丢：排队到动画落静止态后执行，执行时复查当前页。
            gate.queuePending { navigate(destination, searchSong) }
            return
        }
        if (destination is SingleInstanceDestination) {
            val index = stack.indexOfLast { it.destination::class == destination::class }
            if (index >= 0) {
                stack.subList(index + 1, stack.size).clear()
                // 新参数需要独立的页面 ID，避免沿用旧数据的 ViewModel。
                if (stack[index].destination != destination) stack[index] = AppPage(destination)
                return
            }
        }
        val preview = searchSong?.takeIf {
            (destination is SearchResultsDestination || destination is SearchLyricsDestination) &&
                it.uri == (page.destination as? EditMetadataDestination)?.songFileUri
        }
        val next = AppPage(destination, preview?.let { SearchAudioSnapshot(page.id, it) })
        if (preview != null) {
            audio.pageId = next.id
            audio.song = preview.copy(draftLyrics = null, audition = null)
        }
        stack.add(next)
    }

    fun back() {
        if (!isCurrent || stack.size <= 1) return
        if (gate.tryStartTransition()) stack.popPage()
        else gate.queuePending { back() }
    }

    fun returnMetadata(value: LyricsSearchResult) = returnToEditor { EditorResult.Metadata(it, value) }

    fun returnCover(url: String) = returnToEditor { EditorResult.Cover(it, url) }

    private inline fun returnToEditor(result: (String) -> EditorResult) {
        if (!isCurrent) return
        val editor = stack.getOrNull(stack.lastIndex - 1) ?: return
        if (editor.destination !is EditMetadataDestination) return
        pendingResult.value = result(editor.id)
        gate.clearPending()
        stack.popPage()
        gate.markTransition()
    }

    val editorResult: EditorResult?
        get() = pendingResult.value?.takeIf { it.editorId == page.id }

    fun consumeEditorResult() {
        if (editorResult != null) pendingResult.value = null
    }
}
