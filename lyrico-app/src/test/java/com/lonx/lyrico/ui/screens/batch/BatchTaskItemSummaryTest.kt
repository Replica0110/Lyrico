package com.lonx.lyrico.ui.screens.batch

import android.app.Application
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.lyrics.LyricsOperation
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rCN")
class BatchTaskItemSummaryTest {
    private val resources get() = RuntimeEnvironment.getApplication().resources
    private val item = BatchTaskItemEntity(
        itemId = "item", taskId = "task", mediaId = 1, songUri = "content://song", filePath = "/a.mp3",
        fileName = "a.mp3", status = BatchTaskStatus.SKIPPED, progress = null,
        resultJson = "Converted lyrics are unchanged", errorMessage = null, createdAt = 0, updatedAt = 0
    )

    @Test
    fun unchangedLyricsUseTheRecordedOperation() {
        assertEquals("没有歌词行匹配过滤规则\n/a.mp3", item.detailSummary(resources, LyricsOperation.REMOVE_TAGS))
        assertEquals("没有可移除的空行\n/a.mp3", item.detailSummary(resources, LyricsOperation.REMOVE_EMPTY))
        assertEquals("处理后歌词没有变化\n/a.mp3", item.detailSummary(resources, null))
    }

    @Test
    fun skippedItemsSupportOtherTasksMissingReasonsAndUnknownMessages() {
        fun summary(reason: String?) = item.copy(filePath = null, resultJson = reason).detailSummary(resources, null)
        assertEquals("文件名没有变化\ncontent://song", summary("Same file name"))
        assertEquals("未记录跳过原因\ncontent://song", summary(" "))
        assertEquals("custom reason\ncontent://song", summary("custom reason"))
        assertEquals(resources.getString(R.string.batch_skip_low_score) + "\ncontent://song",
            summary("Match score too low: final=0.4, text=0.6"))
    }

    @Test
    fun successAndFailureDoNotShowProcessingResults() {
        val success = item.copy(status = BatchTaskStatus.SUCCEEDED, resultJson = """{"originalPath":"old"}""")
        val failed = success.copy(status = BatchTaskStatus.FAILED, errorMessage = "write failed")
        assertEquals("/a.mp3", success.detailSummary(resources, null))
        assertEquals("/a.mp3\nwrite failed", failed.detailSummary(resources, null))
    }
}
