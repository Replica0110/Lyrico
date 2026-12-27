package com.lonx.lyrico.ui.navigation

import android.os.Parcelable
import androidx.compose.runtime.MutableState
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.lonx.lyrico.data.song.search.LyricsSearchResult
import java.util.UUID
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

// Identity is independent of the arguments so reopening a page never revives a departing editor.
@Serializable
internal data class AppPage(val destination: AppDestination, val id: String) : NavKey {
    constructor(destination: AppDestination) : this(destination, UUID.randomUUID().toString())
}

@Parcelize
internal sealed class EditorResult : Parcelable {
    abstract val editorId: String

    data class Metadata(override val editorId: String, val value: LyricsSearchResult) : EditorResult()
    data class Cover(override val editorId: String, val url: String) : EditorResult()
}

/** Only the current page may change the stack, including during exit animations. */
internal class AppNavigator(
    private val stack: NavBackStack<AppPage>,
    private val page: AppPage,
    private val pendingResult: MutableState<EditorResult?>,
) {
    private val isCurrent get() = stack.lastOrNull() == page

    fun navigate(destination: AppDestination) {
        if (!isCurrent || destination == page.destination) return
        if (destination is SingleInstanceDestination) {
            val index = stack.indexOfLast { it.destination::class == destination::class }
            if (index >= 0) {
                stack.subList(index + 1, stack.size).clear()
                // 新参数需要独立的页面 ID，避免沿用旧数据的 ViewModel。
                if (stack[index].destination != destination) stack[index] = AppPage(destination)
                return
            }
        }
        stack.add(AppPage(destination))
    }

    fun back() {
        if (isCurrent && stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun returnMetadata(value: LyricsSearchResult) = returnToEditor { EditorResult.Metadata(it, value) }

    fun returnCover(url: String) = returnToEditor { EditorResult.Cover(it, url) }

    private inline fun returnToEditor(result: (String) -> EditorResult) {
        if (!isCurrent || stack.size < 2) return
        val editor = stack[stack.lastIndex - 1]
        if (editor.destination !is EditMetadataDestination) return
        pendingResult.value = result(editor.id)
        stack.removeAt(stack.lastIndex)
    }

    val editorResult: EditorResult?
        get() = pendingResult.value?.takeIf { it.editorId == page.id }

    fun consumeEditorResult() {
        if (editorResult != null) pendingResult.value = null
    }
}
