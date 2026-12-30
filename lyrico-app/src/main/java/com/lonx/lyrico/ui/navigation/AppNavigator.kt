package com.lonx.lyrico.ui.navigation

import android.os.Parcelable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

/**
 * 入场转场守卫：新页入场动画播完前，确认的返回只登记为业务退场，
 * 不立即出栈，避免预测转场从静止偏移重新 seek 导致两页错位。
 * 业务退场一旦确认，该页立即不再是当前页，后续导航与回调一律拒绝；
 * 视觉出栈等入场动画结束时执行。退场页 ID 随宿主保存，
 * 进程恢复时先完成出栈，保证编辑结果与返回栈一起恢复。
 * 所有返回入口（宿主 onBack、手势提交、页面 back/回传）都走 requestBack 一处。
 */
internal class EntryGuard(initialDepartingId: String? = null) {
    var enteringId by mutableStateOf<String?>(null)
        private set
    var departingId by mutableStateOf(initialDepartingId)
        private set
    var gestureActive by mutableStateOf(false)

    val active get() = enteringId != null

    fun beginEntry(pageId: String) {
        enteringId = pageId
    }

    fun isDeparting(pageId: String) = departingId == pageId

    /**
     * 统一的返回入口。栈顶不是该页时拒绝；入场中只登记业务退场；
     * 其余情况立即出栈。返回是否受理。
     */
    fun requestBack(stack: NavBackStack<AppPage>, pageId: String): Boolean {
        if (stack.lastOrNull()?.id != pageId || stack.size <= 1) return false
        if (enteringId == pageId) {
            departingId = pageId
        } else {
            stack.popPage()
            if (departingId == pageId) departingId = null
        }
        return true
    }

    /** 入场动画结束：完成已确认的业务退场出栈。 */
    fun finishEntry(stack: NavBackStack<AppPage>) {
        val entering = enteringId
        enteringId = null
        if (departingId != null && departingId == entering &&
            stack.lastOrNull()?.id == departingId
        ) {
            stack.popPage()
        }
        if (departingId == entering) departingId = null
    }

    /** 宿主恢复：退场已确认但出栈未执行时，先完成出栈再展示。 */
    fun restore(stack: NavBackStack<AppPage>) {
        val departing = departingId ?: return
        departingId = null
        if (stack.size > 1 && stack.lastOrNull()?.id == departing) stack.popPage()
    }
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

/** Only the current page may change the stack, including during exit animations. */
internal class AppNavigator(
    private val stack: NavBackStack<AppPage>,
    private val page: AppPage,
    private val pendingResult: MutableState<EditorResult?>,
    private val audio: SearchAudio,
    private val guard: EntryGuard,
) {
    // 业务退场已确认的页面不再是当前页，即使视觉上还没出栈。
    private val isCurrent get() = stack.lastOrNull() == page && !guard.isDeparting(page.id)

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
        if (destination is SingleInstanceDestination) {
            val index = stack.indexOfLast { it.destination::class == destination::class }
            if (index >= 0) {
                stack.subList(index + 1, stack.size).clear()
                // 新参数需要独立的页面 ID，避免沿用旧数据的 ViewModel。
                if (stack[index].destination != destination) {
                    val next = AppPage(destination)
                    guard.beginEntry(next.id)
                    stack[index] = next
                }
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
        guard.beginEntry(next.id)
        stack.add(next)
    }

    fun back() {
        if (isCurrent) guard.requestBack(stack, page.id)
    }

    fun returnMetadata(value: LyricsSearchResult) = returnToEditor { EditorResult.Metadata(it, value) }

    fun returnCover(url: String) = returnToEditor { EditorResult.Cover(it, url) }

    private inline fun returnToEditor(result: (String) -> EditorResult) {
        if (!isCurrent) return
        val editor = stack.getOrNull(stack.lastIndex - 1) ?: return
        if (editor.destination !is EditMetadataDestination) return
        pendingResult.value = result(editor.id)
        guard.requestBack(stack, page.id)
    }

    // 结果在返回栈真正回到编辑页时才交付，与出栈一起恢复。
    val editorResult: EditorResult?
        get() = pendingResult.value?.takeIf { isCurrent && it.editorId == page.id }

    fun consumeEditorResult() {
        if (editorResult != null) pendingResult.value = null
    }
}
