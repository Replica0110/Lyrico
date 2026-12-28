package com.lonx.lyrico.ui.playback

import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.domain.lyrics.LyricsTextTransform
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 每次以未平移的原文为基准。保留最终文本，复制、回填与再次试听都使用同一个结果。 */
internal data class LyricsPreviewSnapshot(
    val original: String,
    val offsetMs: Long = 0L,
    val text: String = original,
    val timeline: LyricsPreviewTimeline? = null,
    val originalTimeline: LyricsPreviewTimeline? = if (offsetMs == 0L) timeline else null,
) {
    suspend fun withOffset(offsetMs: Long): LyricsPreviewSnapshot? {
        if (this.offsetMs == offsetMs && timeline != null) return this
        if (offsetMs == 0L && originalTimeline != null) return LyricsPreviewSnapshot(original, timeline = originalTimeline)
        return withContext(Dispatchers.Default) {
            try {
                val shifted = LyricsTextTransform.shiftOffset(original, offsetMs)
                val parsed = LyricsPreviewTimeline.parse(shifted)
                if (parsed.hasLyrics && (offsetMs == 0L || parsed.hasTiming)) {
                    // 提前可能把多个时间戳截成零。再次微调时需要原时间轴，不能把截断结果向后平移。
                    val source = when {
                        offsetMs == 0L -> parsed
                        offsetMs < 0L -> originalTimeline ?: LyricsPreviewTimeline.parse(original)
                        else -> null
                    }
                    LyricsPreviewSnapshot(original, offsetMs, shifted, parsed, source)
                } else null
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
        }
    }
}

/** 未确认的调整随本次试听跨屏幕旋转保留，不进入下一次试听的保存状态。 */
internal class OffsetAdjustment {
    var value by mutableStateOf<Long?>(null)
        private set
    var exact by mutableStateOf<LyricsPreviewSnapshot?>(null)
    var applying by mutableStateOf(false)

    fun change(offset: Long?) {
        exact = null
        applying = false
        value = offset
    }
}

/** 与打开它的页面共享，关闭试听不等于关闭候选详情。这里不保存 Activity 或页面回调。 */
internal sealed class LyricsAudition(
    initial: LyricsPreviewSnapshot,
    private val ownsSession: (LyricsAudition) -> Boolean,
) {
    protected val isCurrent get() = ownsSession(this)
    val adjustment = OffsetAdjustment()
    var lyrics by mutableStateOf(initial)
        protected set
    var listening by mutableStateOf(false)
        private set

    fun start(): Boolean {
        // 等待曲库增益或默认播放器选择时，发起试听的详情或草稿可能已失效。
        if (!isCurrent) return false
        if (this is Editor && fromSheet) adjustment.change(manualOffset)
        listening = true
        return true
    }

    open fun close() {
        adjustment.change(null)
        listening = false
    }

    abstract fun confirm(result: LyricsPreviewSnapshot): Boolean

    class Editor(
        initial: LyricsPreviewSnapshot,
        val fromSheet: Boolean,
        isCurrent: (LyricsAudition) -> Boolean = { true },
        private val updateDraft: (String, LyricsPreviewSnapshot) -> Boolean,
    ) : LyricsAudition(initial, isCurrent) {
        var manualOffset by mutableStateOf(initial.offsetMs)
        var applied by mutableStateOf(false)
            private set

        override fun confirm(result: LyricsPreviewSnapshot): Boolean {
            // 两个入口按同一份原文平移，回填前校验最近一次确认的草稿。
            if (!isCurrent || lyrics.original != result.original || !updateDraft(lyrics.text, result)) return false
            lyrics = result
            applied = true
            return true
        }
    }

    class Candidate(
        song: SongSearchResult,
        original: String,
        // 综合搜索固定当前记录，只有独立歌词搜索有候选列表。
        choices: List<SongSearchResult>?,
        val sourceIcons: Map<String, String?> = emptyMap(),
        editable: State<Boolean> = mutableStateOf(true),
        isCurrent: (LyricsAudition) -> Boolean = { true },
    ) : LyricsAudition(LyricsPreviewSnapshot(original), isCurrent) {
        val canEditLyrics by editable
        val canApplyLyrics get() = canEditLyrics && choices != null
        var choices by mutableStateOf(choices)
            private set
        var selected by mutableStateOf(song)
            private set
        var pending by mutableStateOf<SongSearchResult?>(null)
            private set
        var applyRequested by mutableStateOf(false)
            private set
        private val offsets = mutableMapOf<String, Long>()

        fun updateChoices(songs: List<SongSearchResult>) {
            if (choices != null) choices = songs
        }

        fun select(song: SongSearchResult) {
            if (!listening) return
            pending = song.takeUnless { it.resultKey == selected.resultKey }
        }

        fun offsetFor(song: SongSearchResult) = offsets[song.resultKey] ?: 0L

        // 渲染设置改变时使用新生成的未平移文本，各候选的偏移仍以自己的原文为基准。
        suspend fun refreshLyrics(original: String): Boolean {
            val offset = offsetFor(selected)
            val rendered = LyricsPreviewSnapshot(original)
            lyrics = if (offset == 0L) rendered else rendered.withOffset(offset) ?: return false
            return true
        }

        fun completeCandidateLoad(
            request: SongSearchResult,
            song: SongSearchResult,
            result: LyricsPreviewSnapshot?,
        ): Boolean {
            if (!listening || pending !== request || request.resultKey != song.resultKey) return false
            pending = null
            if (result == null) return false
            selected = song
            lyrics = result
            return true
        }

        override fun confirm(result: LyricsPreviewSnapshot): Boolean {
            if (!isCurrent || !canEditLyrics || !listening || pending != null || result.original != lyrics.original) return false
            offsets[selected.resultKey] = result.offsetMs
            lyrics = result
            return true
        }

        fun requestApplyLyrics() {
            if (listening && canApplyLyrics && pending == null) applyRequested = true
        }

        override fun close() {
            pending = null
            super.close()
        }
    }
}
