package com.lonx.lyrico.ui.screens.playback

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsPayloadType
import com.lonx.lyrico.data.lyrics.LyricsReadingProvider
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.LyricsResult
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.settings.PlaybackLyricsStyle
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.LyricsSearchResult
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.TopMessageState
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.playback.LyricsPreviewSnapshot
import com.lonx.lyrico.ui.playback.PreviewSong
import com.lonx.lyrico.ui.screens.edit.LyricsOffsetSheet
import com.lonx.lyrico.ui.screens.search.CandidatePreview
import com.lonx.lyrico.ui.screens.search.CandidateSwitchEffect
import com.lonx.lyrico.ui.screens.search.LyricsSearchCandidateUi
import com.lonx.lyrico.ui.screens.search.LyricsUiState
import com.lonx.lyrico.ui.screens.search.SearchResultApplyBottomSheet
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 35], application = Application::class, qualifiers = "zh-rCN-w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LyricsAuditionScreenTest {
    private val raw = """
        [00:01.00]风从桥下吹过
        [00:06.00]水面映着晚霞
        [00:10.00]沿着河岸慢慢走
        [00:15.00]远处的船亮起灯
        [00:20.00]我在街角停下
        [00:25.00]听见雨落在屋檐
        [00:30.00]归途还很长
        [00:35.00]风吹开了云
        [00:40.00]灯火漫过长街
        [00:45.00]夜色流向远方
    """.trimIndent()
    private val song = PreviewSong("content://audio/local", "河岸来信", "林屿", "暮色", 186_000, null)
    private val timeline = LyricsPreviewTimeline.parse(raw)

    @Test
    fun readOnlyDraftKeepsLyricsPlaybackAndCloseWithoutOfferingOffsetChanges() {
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            val audio = LyricsPreviewPlaybackTest.TestPlayer()
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { audio }
            playback.onStart()
            var closed = false
            withDialogs(engine, content = {
                MusicPreviewScreen(
                    song.copy(draftLyrics = raw), null, playback, timeline,
                    false, PlaybackLyricsStyle(), {}, { closed = true },
                )
            }) {
                assertTrue("风从桥下吹过" in texts())
                val labels = nodes().flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                assertFalse(activity.getString(R.string.offset_adjust_hint) in labels)
                assertFalse(activity.getString(R.string.apply_action) in labels)
                click(activity.getString(R.string.menu_play_music))
                frames()
                assertTrue(audio.playWhenReady)
                click(activity.getString(R.string.playback_end))
                assertTrue(closed)
            }
            playback.onStop()
        }
    }

    @Test
    fun readOnlySearchAllowsCandidateSwitchingButNotOffsetOrApply() {
        val first = SongSearchResult("1", "a", "A")
        val second = first.copy(id = "2")
        val config = LyricsRenderConfig(LyricsFormat.PLAIN_LRC, true)
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            val details = CandidatePreview(canEditLyrics = false)
            details.open(first)
            val session = details.prepareAudition(first, raw, config, emptyList(), listOf(first, second))
            session.start()
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { LyricsPreviewPlaybackTest.TestPlayer() }
            playback.onStart()
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    MusicPreviewScreen(
                        song.copy(audition = session), null, playback, timeline,
                        false, PlaybackLyricsStyle(), {}, session::close,
                    )
                }
            }) {
                fun labels() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                assertTrue(activity.getString(R.string.audition_switch) in labels())
                assertFalse(activity.getString(R.string.offset_adjust_hint) in labels())
                assertFalse(activity.getString(R.string.apply_lyrics_only_action) in labels())
                assertTrue("风从桥下吹过" in texts())
                assertFalse(session.confirm(runBlocking { requireNotNull(session.lyrics.withOffset(100L)) }))
                session.requestApplyLyrics()
                assertFalse(session.applyRequested)
                details.canEditLyrics = true
                frames()
                assertTrue(activity.getString(R.string.offset_adjust_hint) in labels())
                assertTrue(activity.getString(R.string.apply_lyrics_only_action) in labels())
                details.canEditLyrics = false
                frames()
                click(activity.getString(R.string.playback_end))
                assertFalse(session.listening)
                assertFalse(session.applyRequested)
            }
            playback.onStop()
        }
    }

    @Test
    fun untimedLyricsShowOneExplanationAndPendingStepsSurviveInitialParsing() {
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            fun editor(text: String) = LyricsAudition.Editor(LyricsPreviewSnapshot(text), true) { _, _ ->
                error("Unexpected draft change")
            }
            val messages = TopMessageState()
            var sheet by mutableStateOf<LyricsAudition.Editor?>(editor("没有时间戳的歌词"))
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides messages) {
                    LyricsOffsetSheet(sheet, { sheet = null }, { error("Unexpected playback") })
                }
            }) {
                fun awaitText(text: String) {
                    val deadline = System.nanoTime() + 5_000_000_000L
                    while (texts().none { it.contains(text) }) {
                        check(System.nanoTime() < deadline) { texts().toString() }
                        frames(2)
                    }
                    frames()
                }
                awaitText(activity.getString(R.string.audition_no_timestamps))
                assertTrue(messages.visible.isEmpty())
                assertFalse("+100ms" in texts() || "-100ms" in texts())
                assertFalse(activity.getString(R.string.audition_listen) in texts())
                assertFalse(activity.getString(R.string.apply_action) in texts())
                click(activity.getString(R.string.cancel))
                frames()
                assertEquals(null, sheet)

                sheet = editor(raw).apply { manualOffset = 300L }
                awaitText("[00:01.300]")
                assertEquals(300L, sheet?.manualOffset)
                assertTrue(messages.visible.isEmpty())
                assertTrue(activity.getString(R.string.audition_listen) in texts())
            }
        }
    }

    @Test
    fun manualSheetHandsOffAPendingOffsetAndOnlyConfirmChangesTheDraft() {
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            var draft = raw
            val editor = LyricsAudition.Editor(LyricsPreviewSnapshot(raw), true) { expected, result ->
                assertEquals(draft, expected)
                draft = result.text
                true
            }
            var sheet by mutableStateOf<LyricsAudition.Editor?>(editor)
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { error("Unexpected playback") }
            playback.onStart()
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    LyricsOffsetSheet(sheet, { sheet = null }, { it.start() })
                    val active = sheet
                    if (active != null && active.listening) {
                        MusicPreviewScreen(
                            song.copy(audition = active), null, playback, active.lyrics.timeline ?: timeline,
                            false, PlaybackLyricsStyle(), {}, active::close,
                        )
                    }
                }
            }) {
                fun tap(label: String) {
                    click(label)
                    frames()
                }
                fun waitForPreview() {
                    val deadline = System.nanoTime() + 5_000_000_000L
                    while (texts().none { it.contains("[00:01.100]") }) {
                        check(System.nanoTime() < deadline) { texts().toString() }
                        frames(2)
                    }
                    frames()
                }
                tap("+100ms")
                waitForPreview()
                assertEquals(raw, draft)
                tap(activity.getString(R.string.audition_listen))
                assertTrue(editor.listening)
                tap(activity.getString(R.string.audition_later, 100))
                assertTrue("+200ms" in texts())
                tap(activity.getString(R.string.cancel))
                assertFalse(editor.listening)
                waitForPreview()
                assertEquals(100L, editor.manualOffset)
                assertEquals(raw, draft)
                tap(activity.getString(R.string.apply_action))
                assertTrue(draft.contains("[00:01.100]"))
                assertEquals(null, sheet)

                // 再次从面板进入试听，播放器确认后直接回编辑页，面板不再重复应用。
                val next = LyricsAudition.Editor(editor.lyrics, true) { expected, result ->
                    assertEquals(draft, expected)
                    draft = result.text
                    true
                }
                sheet = next
                frames()
                tap(activity.getString(R.string.audition_listen))
                assertTrue(next.listening)
                tap(activity.getString(R.string.audition_later, 100))
                assertTrue("+200ms" in texts())
                tap(activity.getString(R.string.apply_action))
                val deadline = System.nanoTime() + 5_000_000_000L
                while (sheet != null && System.nanoTime() < deadline) frames(2)
                assertEquals(null, sheet)
                assertFalse(next.listening)
                assertTrue(draft.contains("[00:01.200]"))
            }
        }
    }

    @Test
    fun editorCanAdjustFromPlaybackAndReopenAtTheLastConfirmedOffset() {
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            var draft = raw
            val editor = LyricsAudition.Editor(LyricsPreviewSnapshot(raw), fromSheet = false) { expected, result ->
                assertEquals(draft, expected)
                draft = result.text
                true
            }
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { error("Unexpected playback") }
            playback.onStart()
            playback.seekTo(16_000L)
            editor.start()
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    MusicPreviewScreen(
                        song.copy(audition = editor), null, playback, editor.lyrics.timeline ?: timeline,
                        false, PlaybackLyricsStyle(), {}, editor::close,
                    )
                }
            }) {
                fun tap(id: Int) {
                    click(activity.getString(id))
                    frames()
                }
                fun confirm(offset: Long) {
                    tap(R.string.apply_action)
                    val deadline = System.nanoTime() + 5_000_000_000L
                    while (editor.lyrics.offsetMs != offset && System.nanoTime() < deadline) frames(2)
                    frames()
                    assertEquals(offset, editor.lyrics.offsetMs)
                    assertTrue(editor.listening)
                    assertEquals(16_000L, playback.positionMs)
                }
                val keys = listOf(
                    R.string.offset_adjust_hint, R.string.playback_follow_line, R.string.menu_play_music,
                    R.string.playback_lyrics_settings, R.string.playback_end,
                ).map { findLabel(activity.getString(it)).boundsInRoot }
                assertTrue(keys.zipWithNext().all { (a, b) -> a.right <= b.left && a.center.y == b.center.y })
                tap(R.string.offset_adjust_hint)
                click(activity.getString(R.string.audition_later, 100))
                frames()
                tap(R.string.playback_follow_line)
                tap(R.string.playback_lyrics_settings)
                assertTrue(activity.getString(R.string.playback_bold) in texts())
                pressBack()
                frames()
                assertTrue("+100ms" in texts())
                assertEquals(raw, draft)
                confirm(100L)
                assertTrue(draft.contains("[00:01.100]"))
                tap(R.string.offset_adjust_hint)
                assertTrue("+100ms" in texts())
                click(activity.getString(R.string.audition_later, 100))
                frames()
                confirm(200L)
                assertTrue(draft.contains("[00:01.200]"))
                tap(R.string.offset_adjust_hint)
                tap(R.string.action_reset)
                tap(R.string.cancel)
                assertTrue(draft.contains("[00:01.200]"))
                tap(R.string.offset_adjust_hint)
                tap(R.string.action_reset)
                confirm(0L)
                assertEquals(raw, draft)
                tap(R.string.playback_end)
                assertFalse(editor.listening)
            }
        }
    }

    @Test
    fun mainSearchCanListenFromBothTabsAndReturnsToTheSameFields() {
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            val result = SongSearchResult("1", "a", "歌词源 A", song.title, song.artist, song.album, date = "2025")
            val targets = setOf(
                MetadataFieldTarget.TITLE, MetadataFieldTarget.ARTIST, MetadataFieldTarget.ALBUM,
                MetadataFieldTarget.DATE, MetadataFieldTarget.LYRICS,
            )
            var unchecked by mutableStateOf(emptySet<MetadataFieldTarget>())
            val session = LyricsAudition.Candidate(result, raw, choices = null)
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { error("Unexpected playback") }
            var requests = 0
            var applied: LyricsSearchResult? = null
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    SearchResultApplyBottomSheet(
                        show = true, listening = session.listening, onListen = session::start,
                        song = result, supportsLyrics = true, preview = LyricsUiState(result, content = session.lyrics.text),
                        showAllFields = false, visibleTargets = targets, uncheckedTargets = unchecked,
                        onSelectionChange = { unchecked = targets - it }, onLoadLyrics = { requests++ },
                        onOpenLyricsConfig = {}, onDismissRequest = {}, onDismissFinished = {}, onApply = { applied = it },
                    )
                    if (session.listening) {
                        MusicPreviewScreen(
                            song.copy(audition = session), null, playback, session.lyrics.timeline ?: timeline,
                            false, PlaybackLyricsStyle(), {}, session::close,
                        )
                    }
                }
            }) {
                fun tap(id: Int) {
                    click(activity.getString(id))
                    frames()
                }
                fun assertCompactTabs(selectedIndex: Int) {
                    val tabs = nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
                        .sortedBy { it.boundsInRoot.left }
                    assertEquals(2, tabs.size)
                    tabs.forEachIndexed { index, tab ->
                        assertEquals(index == selectedIndex, tab.config[SemanticsProperties.Selected])
                    }
                    val data = tabs.first().boundsInRoot
                    val lyrics = tabs.last().boundsInRoot
                    assertEquals(6f, lyrics.left - data.right, 1f)
                    assertTrue(lyrics.right - data.left < 180f)
                    if (engine == UiEngine.MIUIX) assertEquals(32f, data.height, 1f)
                }
                assertCompactTabs(0)
                assertTrue(song.album in texts())
                click(song.album)
                frames()
                assertEquals(setOf(MetadataFieldTarget.ALBUM), unchecked)
                tap(R.string.audition_listen)
                assertTrue(session.listening)
                tap(R.string.playback_end)
                assertTrue(song.album in texts())
                tap(R.string.label_lyrics)
                assertCompactTabs(1)
                assertTrue(texts().toString(), texts().any { it.contains("水面映着晚霞") })
                tap(R.string.audition_listen)
                assertTrue(session.listening)
                tap(R.string.offset_adjust_hint)
                val readout = findLabel("0ms")
                assertFalse(generateSequence(readout) { it.parent }.any { SemanticsActions.OnClick in it.config })
                click(activity.getString(R.string.audition_later, 100))
                frames()
                assertTrue("+100ms" in texts())
                tap(R.string.action_reset)
                assertTrue("0ms" in texts())
                click(activity.getString(R.string.audition_earlier, 100))
                frames()
                tap(R.string.audition_done)
                val deadline = System.nanoTime() + 5_000_000_000L
                while (session.lyrics.offsetMs == 0L && System.nanoTime() < deadline) frames(2)
                assertEquals(-100L, session.lyrics.offsetMs)
                frames()
                tap(R.string.playback_end)
                assertTrue(texts().toString(), texts().any { it.contains("[00:05.900]") })
                assertEquals(1, requests)
                assertEquals(setOf(MetadataFieldTarget.ALBUM), unchecked)
                assertEquals(null, applied)
                tap(R.string.apply_action)
                assertEquals(targets - MetadataFieldTarget.ALBUM, applied?.applyTargets)
                assertEquals(session.lyrics.text, applied?.lyrics)
            }
        }
    }

    @Test
    @androidx.media3.common.util.UnstableApi
    fun replayAndSeekImmediatelyAfterResetUseTheOriginalTimeOfTheClippedFirstLine() {
        val clipped = runBlocking { requireNotNull(LyricsPreviewSnapshot(raw).withOffset(-5_000L)) }
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            val audio = LyricsPreviewPlaybackTest.TestPlayer()
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { audio }
            playback.onStart()
            playback.seekTo(500L)
            val session = LyricsAudition.Editor(clipped, fromSheet = false) { _, _ -> error("Unexpected write") }
            session.start()
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    MusicPreviewScreen(
                        song.copy(audition = session), null, playback, clipped.timeline,
                        false, PlaybackLyricsStyle(), {}, session::close,
                    )
                }
            }) {
                click(activity.getString(R.string.offset_adjust_hint))
                frames()
                click(activity.getString(R.string.action_reset))
                frames(2)
                click(activity.getString(R.string.audition_replay))
                assertEquals(0L, audio.position)
                frames(2)
                click(timeline.lines.first().text)
                assertEquals(1_000L, audio.position)
                assertEquals(-5_000L, session.lyrics.offsetMs)
                playback.onStop()
            }
        }
    }

    @Test
    @androidx.media3.common.util.UnstableApi
    fun replayReturnsToTheSameAdjustedLineAndKeepsTheCurrentSong() {
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            val audio = LyricsPreviewPlaybackTest.TestPlayer()
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { audio }
            playback.onStart()
            playback.seekTo(16_000L)
            val session = LyricsAudition.Editor(LyricsPreviewSnapshot(raw), fromSheet = true) { _, _ ->
                error("Unexpected write")
            }
            session.start()
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    MusicPreviewScreen(
                        song.copy(audition = session), null, playback, timeline,
                        false, PlaybackLyricsStyle(), {}, session::close,
                    )
                }
            }) {
                click(activity.getString(R.string.audition_later, 100))
                frames()
                repeat(2) {
                    click(activity.getString(R.string.audition_replay))
                    frames()
                    // 当前句从 15 秒延后 100ms，每次都从句首前 1.5 秒重听。
                    assertEquals(13_600L, audio.position)
                    assertTrue(audio.playWhenReady)
                    assertEquals(1, audio.loadCount)
                    assertEquals(song.uri, audio.item.localConfiguration?.uri.toString())
                    assertTrue("+100ms" in texts())
                }
                playback.onStop()
            }
        }
    }

    @Test
    fun untimedCandidatesStartAtTheTopOnlyAfterASuccessfulSwitch() {
        val first = SongSearchResult("1", "a", "A")
        val second = first.copy(pluginId = "b", pluginName = "B")
        val plain = (1..50).joinToString("\n") { "甲第${it}行" }
        val paragraphs = (1..50).joinToString("") { "<p>甲第${it}行</p>" }
        val ttml = """<tt xmlns="http://www.w3.org/ns/ttml"><body><div>$paragraphs</div></body></tt>"""
        for (source in listOf(plain, ttml)) {
            val initial = LyricsPreviewTimeline.parse(source)
            assertFalse(initial.hasTiming)
            assertEquals(source == plain, initial.lines.isEmpty())
            val next = source.replace('甲', '乙')
            val result = LyricsPreviewSnapshot(next, timeline = LyricsPreviewTimeline.parse(next))
            for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
                val session = LyricsAudition.Candidate(first, source, listOf(first, second))
                session.start()
                var parsed by mutableStateOf(initial)
                val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { error("Unexpected playback") }
                withDialogs(engine, content = {
                    CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                        MusicPreviewScreen(
                            song.copy(audition = session), null, playback, session.lyrics.timeline ?: parsed,
                            false, PlaybackLyricsStyle(), {}, session::close,
                        )
                    }
                }) {
                    fun list() = nodes().single { SemanticsProperties.VerticalScrollAxisRange in it.config }
                    fun scroll() = list().config[SemanticsProperties.VerticalScrollAxisRange].value()
                    assertTrue(list().config[SemanticsActions.ScrollBy].action!!.invoke(0f, 350f))
                    frames()
                    val previous = scroll()
                    assertTrue(previous > 0f)
                    parsed = LyricsPreviewTimeline.parse(source)
                    session.select(second)
                    frames()
                    assertEquals(previous, scroll(), 0.1f)
                    assertFalse(session.completeCandidateLoad(second, second, null))
                    frames()
                    assertEquals(previous, scroll(), 0.1f)
                    session.select(second)
                    assertTrue(session.completeCandidateLoad(second, second, result))
                    frames()
                    assertEquals(0f, scroll(), 0.1f)
                    assertTrue(texts().any { it.startsWith("乙第1行") })
                }
            }
        }
    }

    @Test
    fun switchingToTimedLyricsReplaysTheLatestGroupWhileBothVoicesAreHighlighted() {
        val first = SongSearchResult("1", "a", "A")
        val second = first.copy(id = "2")
        val duet = """
            [00:10.00]v1:<00:10.00>主唱<00:20.00>
            [00:12.00]v2:<00:12.00>应和<00:13.00>
            [00:22.00]v1:下一句
        """.trimIndent()
        val result = LyricsPreviewSnapshot(duet, timeline = LyricsPreviewTimeline.parse(duet))
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            val session = LyricsAudition.Candidate(first, raw, listOf(first, second))
            session.start()
            val audio = LyricsPreviewPlaybackTest.TestPlayer()
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { audio }
            playback.onStart()
            playback.seekTo(14_000L)
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    MusicPreviewScreen(
                        song.copy(audition = session), null, playback, session.lyrics.timeline ?: timeline,
                        false, PlaybackLyricsStyle(), {}, session::close,
                    )
                }
            }) {
                session.select(second)
                assertTrue(session.completeCandidateLoad(second, second, result))
                frames()
                assertEquals(14_000L, playback.positionMs)
                click(activity.getString(R.string.offset_adjust_hint))
                frames()
                fun active(text: String) = generateSequence(findLabel(text)) { it.parent }
                    .firstNotNullOf { it.config.getOrNull(SemanticsProperties.Selected) }
                assertTrue(active("主唱"))
                assertTrue(active("应和"))
                click(activity.getString(R.string.audition_replay))
                frames()
                assertEquals(10_500L, audio.position)
                assertTrue(audio.playWhenReady)
            }
            playback.onStop()
        }
    }

    @Test
    fun changingSourcesRendersOnlyTheLatestSelectionAndKeepsPlaybackPaused() {
        val first = SongSearchResult("1", "a", "A", "本地版本")
        val slow = first.copy(pluginId = "b")
        val next = first.copy(pluginId = "c")
        val session = LyricsAudition.Candidate(first, raw, listOf(first, slow, next))
        val loading = CompletableDeferred<Unit>()
        val config = LyricsRenderConfig(
            LyricsFormat.PLAIN_LRC, true, conversionMode = ConversionMode.TRADITIONAL_TO_SIMPLIFIED,
        )
        val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { error("Unexpected playback") }
        playback.onStart()
        playback.seekTo(16_000L)
        session.start()
        withDialogs(UiEngine.MIUIX, content = {
            CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                CandidateSwitchEffect(session, load = { request ->
                    if (request == slow) loading.await()
                    val text = if (request == slow) "旧版本" else "音樂"
                    LyricsSearchCandidateUi(request, LyricsResult(
                        emptyMap(), emptyList(), null, null, payloadType = LyricsPayloadType.RAW_PLAIN_LRC,
                        rawPlainLrc = "[00:15.00]" + text,
                    ))
                }, config, null, LyricsReadingProvider { _, _, _ -> error("Unexpected annotation") })
                MusicPreviewScreen(
                    song.copy(audition = session), null, playback, session.lyrics.timeline ?: timeline,
                    false, PlaybackLyricsStyle(), {}, session::close,
                )
            }
        }) {
            session.select(slow)
            frames()
            assertTrue("远处的船亮起灯" in texts())
            session.select(next)
            val deadline = System.nanoTime() + 5_000_000_000L
            while (session.pending != null && System.nanoTime() < deadline) frames(2)
            loading.complete(Unit)
            frames()
            assertEquals(next, session.selected)
            assertTrue(texts().toString(), "音乐" in texts())
            assertEquals("[00:15.000]音乐", session.lyrics.text)
            assertEquals(16_000L, playback.positionMs)
            assertFalse(playback.isPlaying)
        }
    }

    @Test
    @Config(sdk = [28])
    fun longSourceAndAlbumFitOneLineWithOffsetAndCounterOnNarrowScreens() {
        val entry = SongSearchResult(
            "17", "a", "很长的歌词来源名称和版本信息", song.title, song.artist,
            "林屿与南岸管弦乐团夏季巡回演唱会现场录音专辑",
        )
        val choices = List(74) { entry.copy(id = (it + 1).toString()) }
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            val candidate = LyricsAudition.Candidate(entry, raw, choices)
            candidate.start()
            val adjusted = runBlocking { requireNotNull(candidate.lyrics.withOffset(10_000L)) }
            assertTrue(candidate.confirm(adjusted))
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { error("Unexpected playback") }
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    Box(Modifier.width(320.dp)) {
                        MusicPreviewScreen(
                            song.copy(audition = candidate), null, playback, adjusted.timeline,
                            false, PlaybackLyricsStyle(), {}, candidate::close,
                        )
                    }
                }
            }) {
                val source = findLabel(entry.pluginName).boundsInRoot
                val version = findLabel(entry.album).boundsInRoot
                val amount = findLabel("+10000ms").boundsInRoot
                val counter = findLabel("17 / 74").boundsInRoot
                assertTrue(source.width > 0 && version.width > 0)
                assertTrue(source.right < version.left && version.right < amount.left)
                assertTrue(amount.right < counter.left)
                assertEquals(source.center.y, version.center.y, 2f)
                assertEquals(source.center.y, counter.center.y, 2f)
            }
        }
    }

    @Test
    fun sourceHeaderFollowsTheVisibleGroupWhenOpeningAndScrolling() {
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            val choices = listOf("A", "B").flatMap { source ->
                List(12) { index ->
                    SongSearchResult("$index", source, "歌词源 $source", "版本 $source$index", song.artist, song.album)
                }
            }
            val selected = choices[18]
            val session = LyricsAudition.Candidate(selected, raw, choices)
            session.start()
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { error("Unexpected playback") }
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    MusicPreviewScreen(
                        song.copy(audition = session), null, playback, timeline,
                        false, PlaybackLyricsStyle(), {}, session::close,
                    )
                }
            }) {
                click(activity.getString(R.string.audition_switch))
                frames()
                fun list() = nodes().last { SemanticsActions.ScrollToIndex in it.config }
                fun checkHeader(label: String) {
                    val header = generateSequence(findLabel(label)) { it.parent }
                        .first { SemanticsProperties.Heading in it.config }
                    assertEquals(list().boundsInRoot.top, header.boundsInRoot.top, 1f)
                }
                fun scrollTo(index: Int) {
                    assertTrue(list().config[SemanticsActions.ScrollToIndex].action!!.invoke(index))
                    frames()
                }
                checkHeader("歌词源 B")
                val row = generateSequence(findLabel(selected.title)) { it.parent }
                    .first { SemanticsProperties.Selected in it.config }
                assertTrue(row.config[SemanticsProperties.Selected])
                assertTrue(row.boundsInRoot.top >= findLabel("歌词源 B").boundsInRoot.bottom)
                scrollTo(4)
                checkHeader("歌词源 A")
                scrollTo(16)
                checkHeader("歌词源 B")
                assertEquals(selected, session.selected)
                assertEquals(null, session.pending)
            }
        }
    }

    @Test
    fun offsetCanBeCancelledOrConfirmedWithoutSeekingOrChangingTheSong() {
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            val first = SongSearchResult("1", "a", "歌词源 A", "河岸来信", "林屿", "暮色", 186_000)
            val remix = first.copy(
                id = "2", title = "河岸来信 (伴奏)", duration = 184_000,
                artist = "林屿、夏川、南岸管弦乐团、星海室内合唱团、山谷工作室", album = "暮色精选集",
            )
            val second = first.copy(
                pluginId = "b", pluginName = "歌词源 B", title = "河岸来信 (现场版)", album = "夏夜现场", duration = 225_000,
            )
            val candidate = LyricsAudition.Candidate(first, raw, listOf(first, remix, second))
            candidate.start()
            val playback = LyricsPreviewPlayback(song.uri, song.durationMs) { error("Unexpected playback") }
            playback.onStart()
            playback.seekTo(16_000L)
            withDialogs(engine, content = {
                CompositionLocalProvider(LocalTopMessages provides remember { TopMessageState() }) {
                    MusicPreviewScreen(
                        song.copy(audition = candidate), null, playback, candidate.lyrics.timeline ?: timeline,
                        false, PlaybackLyricsStyle(), {}, candidate::close,
                    )
                }
            }) {
                fun tap(id: Int) {
                    click(activity.getString(id))
                    frames()
                }
                val sourceRow = findLabel(activity.getString(R.string.audition_switch)).boundsInRoot
                val track = findLabel(activity.getString(R.string.lyrics_preview_position)).boundsInRoot
                val counter = findLabel("1 / 3").boundsInRoot
                val source = findLabel(first.pluginName).boundsInRoot
                val sourceAlbum = findLabel(first.album).boundsInRoot
                assertEquals(track.left, sourceRow.left, 0.5f)
                assertEquals(track.right, sourceRow.right, 0.5f)
                assertTrue(sourceRow.height < 48f)
                assertTrue(source.left < findLabel(song.title).boundsInRoot.left)
                assertTrue(source.right < sourceAlbum.left && sourceAlbum.right < counter.left)
                assertEquals(source.center.y, sourceAlbum.center.y, 2f)
                assertFalse(activity.getString(R.string.offset_adjust_hint) in texts())
                assertFalse(activity.getString(R.string.apply_lyrics_only_action) in texts())
                tap(R.string.offset_adjust_hint)
                repeat(3) {
                    click(activity.getString(R.string.audition_later, 100))
                    frames(6)
                }
                frames()
                assertTrue("+300ms" in texts())
                assertEquals(counter, findLabel("1 / 3").boundsInRoot)
                assertTrue(texts().any { it.contains(first.pluginName) })
                assertFalse(activity.getString(R.string.audition_replay) in texts())
                val beforeRelease = hold(activity.getString(R.string.audition_later, 100)) {
                    frames(65)
                    requireNotNull(candidate.adjustment.value)
                }
                frames()
                assertTrue(beforeRelease > 400L)
                assertEquals(beforeRelease, candidate.adjustment.value)
                assertTrue(texts().toString(), "+${beforeRelease}ms" in texts())
                pressBack()
                frames()
                assertEquals(raw, candidate.lyrics.text)
                assertTrue(candidate.listening)
                tap(R.string.offset_adjust_hint)
                click(activity.getString(R.string.audition_later, 100))
                frames()
                tap(R.string.audition_done)
                val deadline = System.nanoTime() + 5_000_000_000L
                while (candidate.lyrics.offsetMs == 0L && System.nanoTime() < deadline) {
                    frames(2)
                    Thread.yield()
                }
                frames()
                assertEquals(texts().toString(), 100L, candidate.lyrics.offsetMs)
                assertTrue(candidate.lyrics.text.contains("[00:15.100]"))
                assertEquals(counter, findLabel("1 / 3").boundsInRoot)
                val sourceCount = texts().count { it == first.pluginName }
                tap(R.string.audition_switch)
                assertTrue(remix.title in texts())
                val artist = findLabel(remix.artist).boundsInRoot
                val album = findLabel(remix.album).boundsInRoot
                assertTrue(album.height > 0 && album.top >= artist.bottom)
                assertEquals(sourceCount + 1, texts().count { it == first.pluginName })
                assertTrue("03:04" in texts())
                assertTrue("+100ms" in texts())
                click(second.title)
                frames()
                assertEquals(second, candidate.pending)
                assertFalse(candidate.applyRequested)
                assertEquals(16_000L, playback.positionMs)
                assertFalse(playback.isPlaying)
                candidate.select(first)
                frames()
                tap(R.string.apply_lyrics_only_action)
                assertTrue(candidate.applyRequested)
                assertFalse(candidate.listening)
            }
        }
    }
}
