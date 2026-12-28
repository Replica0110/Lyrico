package com.lonx.lyrico.ui.components.sheet

import android.app.Application
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.BottomBarStyle
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.ThemeMode
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.LocalGlassTopBar
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.effect.MiuixBackdropContent
import com.lonx.lyrico.ui.screens.album.AlbumActionsUiState
import com.lonx.lyrico.ui.screens.album.AlbumReplayGainProgressBottomSheet
import com.lonx.lyrico.ui.screens.artist.ArtistPosterEmbedUiState
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterProgressSheet
import com.lonx.lyrico.ui.screens.batch.BatchEditSaveProgressSheet
import com.lonx.lyrico.ui.screens.batch.BatchEditUiState
import com.lonx.lyrico.ui.screens.batch.BatchExportBottomSheet
import com.lonx.lyrico.ui.screens.batch.BatchExportUiState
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
import java.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w1016dp-h714dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MiuixProgressSheetTest {
    @Test
    fun scrollingBodyKeepsItsViewportBehindNavigationBar() = withComposeHost(width = 800, height = 400) {
        var viewport = Rect.Zero
        setContent {
            LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                Scaffold(popupHost = { MiuixPopupHost() }) {
                    MiuixBackdropContent {
                        MiuixBottomSheet(show = true, onDismissRequest = {}, contentHandlesBottomInsets = true) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().onGloballyPositioned { viewport = it.boundsInRoot() },
                                contentPadding = LocalSheetHeaderPadding.current,
                            ) {
                                items(40) { Text("Row $it", Modifier.height(48.dp)) }
                            }
                        }
                    }
                }
            }
        }
        repeat(30) { frame() }
        assertTrue(viewport.height > 0f)
        val before = viewport
        ViewCompat.dispatchApplyWindowInsets(
            root,
            WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 24))
                .build(),
        )
        repeat(12) { frame() }
        assertEquals(before.bottom, viewport.bottom, 1f)
        assertTrue(viewport.bottom > 376f)
    }

    @Test
    fun landscapeSheetKeepsCenteredContentAndClearsBottomNavigation() {
        MiuixTopBarEffect.entries.forEach { checkLandscapeSheetInsets(it) }
    }

    private fun checkLandscapeSheetInsets(effect: MiuixTopBarEffect) = withComposeHost(width = 800, height = 400) {
        var body = Rect.Zero
        setContent {
            CompositionLocalProvider(
                LocalUiAppearance provides UiAppearanceSettings(miuixTopBar = effect),
            ) {
                LyricoMiuixTheme(ThemeMode.LIGHT, null, false) {
                    Scaffold(popupHost = { MiuixPopupHost() }) {
                        MiuixBackdropContent {
                            MiuixBottomSheet(show = true, onDismissRequest = {}) {
                                Text("Body", Modifier.fillMaxWidth().height(40.dp).onGloballyPositioned {
                                    body = it.boundsInRoot()
                                })
                            }
                        }
                    }
                }
            }
        }
        repeat(30) { frame() }
        val before = body
        assertTrue(before.width > 0f)
        ViewCompat.dispatchApplyWindowInsets(
            root,
            WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(48, 0, 0, 24))
                .build(),
        )
        repeat(12) { frame() }
        assertEquals(before.width, body.width, 0.5f)
        assertEquals(before.center.x, body.center.x, 0.5f)
        assertEquals(effect.name, before.bottom - 24f, body.bottom, 1f)
    }

    @Test
    fun sheetHeaderFollowsTopBarAndKeepsToolsAndFooterFixed() {
        for (effect in MiuixTopBarEffect.entries) {
            var show by mutableStateOf(true)
            var finished = 0
            var glassTools = false
            var headerPadding = 0.dp
            val appearance = UiAppearanceSettings(miuixTopBar = effect, miuixBottomBar = BottomBarStyle.STANDARD)
            withDialogs(UiEngine.MIUIX, appearance = appearance, content = {
                MiuixBottomSheet(
                    show = show,
                    title = "Title",
                    onDismissRequest = { show = false },
                    onDismissFinished = { finished++ },
                    tools = {
                        glassTools = LocalGlassTopBar.current
                        Text("Tools")
                    },
                    footer = { Text("Footer") },
                ) {
                    val padding = LocalSheetHeaderPadding.current
                    headerPadding = padding.calculateTopPadding()
                    LazyColumn(contentPadding = padding) {
                        items(40) { Text("Row $it", Modifier.fillMaxWidth().height(48.dp)) }
                    }
                }
            }) {
                assertEquals(effect != MiuixTopBarEffect.STANDARD, glassTools)
                assertEquals(effect == MiuixTopBarEffect.GLASS_BLUR, headerPadding > 0.dp)
                val tools = findLabel("Tools").boundsInRoot
                val footer = findLabel("Footer").boundsInRoot
                val firstRow = findLabel("Row 0").boundsInRoot
                assertTrue(firstRow.top >= tools.bottom)
                assertEquals(if (glassTools) 12f else 24f, firstRow.left, 0.5f)
                assertEquals(if (glassTools) 16f else 12f, 800f - footer.bottom, 4f)
                val list = nodes().first { SemanticsActions.ScrollBy in it.config }
                assertTrue(list.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 160f))
                frames()
                assertEquals(tools, findLabel("Tools").boundsInRoot)
                assertEquals(footer, findLabel("Footer").boundsInRoot)
                pressBack()
                frames()
                assertEquals(1, finished)
            }
        }
    }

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
    fun batchExport() {
        val start = BatchExportUiState(showProgressDialog = true, isRunning = true, progress = 0 to 0)
        val queued = start.copy(currentTaskId = "task")
        checkSheet(BatchExportUiState(), start, queued, queued.copy(progress = 2 to 4), "2 / 4") {
            BatchExportBottomSheet(it, {}, {}, {})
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
