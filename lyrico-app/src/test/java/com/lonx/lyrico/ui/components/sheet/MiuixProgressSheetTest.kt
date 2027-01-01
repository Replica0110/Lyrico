package com.lonx.lyrico.ui.components.sheet

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.MiuixBackdropContent
import com.lonx.lyrico.ui.screens.album.AlbumActionsUiState
import com.lonx.lyrico.ui.screens.album.AlbumReplayGainProgressBottomSheet
import com.lonx.lyrico.ui.screens.artist.ArtistPosterEmbedUiState
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterProgressSheet
import com.lonx.lyrico.ui.screens.batch.BatchEditSaveProgressSheet
import com.lonx.lyrico.ui.screens.batch.BatchEditUiState
import com.lonx.lyrico.ui.screens.batch.BatchFileTransferBottomSheet
import com.lonx.lyrico.ui.screens.batch.BatchFileTransferUiState
import com.lonx.lyrico.ui.screens.batch.BatchLyricsFormatBottomSheet
import com.lonx.lyrico.ui.screens.batch.BatchLyricsFormatUiState
import com.lonx.lyrico.ui.screens.batch.BatchMatchBottomSheet
import com.lonx.lyrico.ui.screens.batch.BatchMatchUiState
import com.lonx.lyrico.ui.screens.batch.BatchRGBottomSheet
import com.lonx.lyrico.ui.screens.batch.BatchRenameProgressSheet
import com.lonx.lyrico.ui.screens.batch.BatchRenameUiState
import com.lonx.lyrico.ui.screens.batch.BatchReplayGainUiState
import com.lonx.lyrico.ui.theme.LyricoMiuixTheme
import com.lonx.lyrico.ui.withComposeHost
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w1016dp-h714dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MiuixProgressSheetTest {
    @Test
    fun batchMatch() {
        val start = BatchMatchUiState(isRunning = true, batchProgress = 0 to 0)
        val queued = start.copy(currentTaskId = "task")
        val running = queued.copy(
            batchProgress = 1 to 778,
            successCount = 1,
            fileProgressMap = mapOf("song.flac" to 0.55f),
        )
        checkSheet(BatchMatchUiState(), start, queued, running, "1 / 778", "song.flac", "55%") {
            BatchMatchBottomSheet(it, {}, {}, enableNestedScroll = false, onAbort = {})
        }
    }

    @Test
    fun batchReplayGain() {
        val start = BatchReplayGainUiState(showProgressDialog = true, isRunning = true, progress = 0 to 0)
        val queued = start.copy(currentTaskId = "task")
        val running = queued.copy(progress = 1 to 4, fileProgressMap = mapOf("next.flac" to 0.25f))
        checkSheet(BatchReplayGainUiState(), start, queued, running, "1 / 4", "next.flac", "25%") {
            BatchRGBottomSheet(it, {}, {}, {})
        }
    }

    @Test
    fun lyricsProcessing() {
        val start = BatchLyricsFormatUiState(showProgressDialog = true, isRunning = true, progress = 0 to 0)
        val queued = start.copy(currentTaskId = "task")
        checkSheet(BatchLyricsFormatUiState(), start, queued, queued.copy(progress = 2 to 4), "2 / 4") {
            BatchLyricsFormatBottomSheet(it, {}, {}, {})
        }
    }

    @Test
    fun batchFileTransfer() {
        val start = BatchFileTransferUiState(showProgressDialog = true, isRunning = true, progress = 0 to 0)
        val queued = start.copy(currentTaskId = "task")
        checkSheet(BatchFileTransferUiState(), start, queued, queued.copy(progress = 2 to 4), "2 / 4") {
            BatchFileTransferBottomSheet(it, {}, {})
        }
    }

    @Test
    fun batchSave() {
        val start = BatchEditUiState(saveProgressBottomSheet = true, isSaving = true, saveTotal = 4)
        val running = start.copy(saveProgress = 2, currentFile = "save.flac")
        checkSheet(BatchEditUiState(), start, start.copy(saveTotal = 0), running, "2 / 4", "save.flac") {
            BatchEditSaveProgressSheet(it, {}, {}, {}, {})
        }
    }

    @Test
    fun batchRename() {
        val start = BatchRenameUiState(isRenamingInProgress = true, renameProgress = 0 to 0)
        val queued = start.copy(currentTaskId = "task")
        val running = queued.copy(renameProgress = 2 to 4, currentFile = "rename.flac")
        checkSheet(BatchRenameUiState(), start, queued, running, "2 / 4", "rename.flac") {
            BatchRenameProgressSheet(it, {}, {})
        }
    }

    @Test
    fun completedRenameDismissesInsteadOfAborting() {
        var state by mutableStateOf(BatchRenameUiState())
        var dismissed = false
        withDialogs(UiEngine.MIUIX, content = {
            BatchRenameProgressSheet(state, onDismiss = { dismissed = true }, onAbort = { error("Stale abort") })
        }) {
            state = BatchRenameUiState(isRenamingInProgress = true, renameProgress = 0 to 1)
            frames()
            state = state.copy(isRenamingInProgress = false, renameProgress = 1 to 1)
            frames()
            click(activity.getString(R.string.confirm))
            assertTrue(dismissed)
        }
    }

    @Test
    fun albumReplayGain() {
        val start = AlbumActionsUiState(
            isCalculatingAlbumReplayGain = true,
            showAlbumReplayGainProgressDialog = true,
            albumReplayGainSongCount = 4,
        )
        val running = start.copy(albumReplayGainProgress = 0.5f, albumReplayGainWrittenCount = 2)
        checkSheet(AlbumActionsUiState(), start, start.copy(albumReplayGainProgress = 0.1f), running, "50%", "2 / 4") {
            AlbumReplayGainProgressBottomSheet(it, {}, {}, {})
        }
    }

    @Test
    fun artistPoster() {
        val start = ArtistPosterEmbedUiState(isRunning = true, total = 4)
        val running = start.copy(done = 2, activeSong = "Song B")
        checkSheet(ArtistPosterEmbedUiState(), start, start.copy(activeSong = "Song A"), running, "50%", "Song B") {
            ArtistPosterProgressSheet(it, it.hasContent, "Poster", {}, {}, {})
        }
    }

    private fun <T> checkSheet(
        hidden: T,
        start: T,
        duringOpen: T,
        running: T,
        vararg expected: String,
        sheet: @Composable (T) -> Unit,
    ) {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        val state = MutableStateFlow(hidden)
        withComposeHost(width = 1016, height = 714) {
            fun frames(count: Int) = repeat(count) { frame() }
            setContent {
                LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                    Scaffold(popupHost = { MiuixPopupHost() }) {
                        MiuixBackdropContent {
                            val current by state.collectAsStateWithLifecycle()
                            sheet(current)
                        }
                    }
                }
            }
            frames(8)
            state.value = start
            // #236：在弹层交给根 Scaffold 显示的那一帧收到任务信息，再推送实际进度。
            frames(2)
            state.value = duringOpen
            frames(4)
            state.value = running
            frames(60)
            fun texts() = nodes()
                .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
                .map { it.text }
            assertTrue("Expected ${expected.toList()} in ${texts()}", texts().containsAll(expected.toList()))
            state.value = hidden
            frames(3)
            assertTrue("Lost content during exit: ${texts()}", texts().containsAll(expected.toList()))
            frames(60)
            assertTrue("Still visible after exit: ${texts()}", texts().none { it in expected })
        }
    }
}
