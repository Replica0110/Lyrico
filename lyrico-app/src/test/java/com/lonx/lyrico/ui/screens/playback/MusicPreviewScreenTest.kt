package com.lonx.lyrico.ui.screens.playback

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RenderNode
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.descendants
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.PlaybackLyricsFont
import com.lonx.lyrico.data.settings.PlaybackLyricsStyle
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.platform.audio.PlaybackGain
import com.lonx.lyrico.ui.components.dialog.DialogTestHost
import com.lonx.lyrico.ui.components.dialog.withDialogs
import com.lonx.lyrico.ui.playback.PreviewSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MusicPreviewScreenTest {
    private val song = PreviewSong("content://media/audio/12", "Tides", "North Shore", "Dawn", 12_000, null)
    private fun preview(gain: PlaybackGain? = null) = LyricsPreviewPlayback(song.uri, song.durationMs, gain) {
        error("A scrub must not start playback")
    }.apply { onStart() }
    private var playback = preview()

    private val timed = LyricsPreviewTimeline.parse("""
        [00:01.00]First line
        [00:05.00]<00:05.00>Second <00:06.50>line<00:07.00>
        [00:05.00]Reading
        [00:05.00]Translation text
        [00:08.00]Last line
        [00:10.00]Final words
    """.trimIndent())
    private var timeline by mutableStateOf(timed)
    private var style by mutableStateOf(PlaybackLyricsStyle())
    private var closed by mutableStateOf(false)

    @Test
    fun gainCanBeComparedWithoutLyricsInBothThemes() {
        timeline = LyricsPreviewTimeline.parse("")
        val gain = PlaybackGain(AudioTagData(
            replayGainTrackGain = "-6.00 dB", replayGainAlbumGain = "+3.00 dB", replayGainAlbumPeak = "0.8",
        ))
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            playback = preview(gain)
            withPreview(engine) {
                playback.seekTo(4_000L)
                openMore()
                choose(R.string.group_replay_gain)
                assertTrue("-6.00 dB" in texts())
                assertTrue(activity.getString(R.string.playback_gain_limited, "+3.00 dB", "+1.94 dB") in texts())
                click(activity.getString(R.string.label_replaygain_album_gain))
                frames()
                assertEquals(gain.album, playback.selectedGain)
                click(activity.getString(R.string.playback_gain_off))
                frames()
                assertEquals(null, playback.selectedGain)
                assertEquals(4_000L, playback.positionMs)
            }
        }
    }

    @Test
    fun missingGainIsDisabledInBothThemes() {
        val track = R.string.label_replaygain_track_gain
        val album = R.string.label_replaygain_album_gain
        for (engine in listOf(UiEngine.MIUIX, UiEngine.SALT)) {
            for (missing in listOf(track, album)) {
                val gain = PlaybackGain(AudioTagData(
                    replayGainTrackGain = if (missing == track) "" else "-6 dB",
                    replayGainAlbumGain = if (missing == album) null else "0 dB",
                ))
                playback = preview(gain)
                withPreview(engine) {
                    openMore()
                    choose(R.string.group_replay_gain)
                    val label = findLabel(activity.getString(missing))
                    // Miuix 禁用行会移除点击动作，Salt 保留动作并标记 Disabled。排除整个弹层的关闭动作。
                    val row = generateSequence(label) { it.parent }
                        .takeWhile { SemanticsProperties.VerticalScrollAxisRange !in it.config }
                        .firstOrNull { SemanticsActions.OnClick in it.config }
                    assertTrue(row == null || SemanticsProperties.Disabled in row.config)
                    click(activity.getString(if (missing == track) album else track))
                    row?.config?.getOrNull(SemanticsActions.OnClick)?.action?.invoke()
                    assertEquals(gain.track ?: gain.album, playback.selectedGain)
                }
            }
        }
    }

    @Test
    @Config(sdk = [28, 35])
    fun miuixPreview() = checkPreview(UiEngine.MIUIX)

    @Test
    fun saltPreview() = checkPreview(UiEngine.SALT)

    @Test
    @Config(sdk = [28, 35])
    fun miuixProgressPixelsAndScrubbing() = withPreview(UiEngine.MIUIX) {
        checkPlaybackProgress(activity.requireViewById(android.R.id.content), nodes())
    }

    @Test
    fun saltProgressPixelsAndScrubbing() = withPreview(UiEngine.SALT) {
        checkPlaybackProgress(activity.requireViewById(android.R.id.content), nodes())
    }

    @Test
    fun backClosesGlassMenuBeforePreview() = withPreview(UiEngine.MIUIX) {
        val root = activity.requireViewById<ViewGroup>(android.R.id.content)
        val more = findLabel(activity.getString(R.string.cd_more_actions))
        val bounds = generateSequence(more) { it.parent }.first { SemanticsActions.OnClick in it.config }.boundsInRoot
        assertEquals(48f, bounds.width, 0.5f)
        assertEquals(48f, bounds.height, 0.5f)
        // 在三点图标旁取样，与按钮外的页面底色比较。
        val strip = Bitmap.createBitmap(56, 1, Bitmap.Config.ARGB_8888)
        val sample = Canvas(strip)
        sample.translate(-bounds.left, -bounds.center.y)
        root.getChildAt(0).draw(sample)
        assertEquals(strip.getPixel(54, 0), strip.getPixel(12, 0))
        strip.recycle()

        openMore()
        val layer = RenderNode("PlaybackMenu")
        val canvas = layer.beginRecording(root.width, root.height)
        try {
            root.draw(canvas)
        } finally {
            layer.endRecording()
        }
        val keepAwake = activity.getString(R.string.playback_keep_awake)
        assertTrue(keepAwake in texts())
        pressBack()
        frames()
        assertFalse(keepAwake in texts())
        assertFalse(closed)
        pressBack()
        assertTrue(closed)
    }

    @Test
    @Config(sdk = [28, 35])
    fun miuixLyricsSettings() = checkLyricsSettings(UiEngine.MIUIX)

    @Test
    fun saltLyricsSettings() = checkLyricsSettings(UiEngine.SALT)

    @Test
    fun lyricsAndPlayedTrackStayNeutralOnTintedThemes() {
        for (dark in listOf(true, false)) {
            val background = if (dark) Color(0xFF11101A) else Color(0xFFFFF9F3)
            val colors = PlaybackColors(background = background, text = Color.Blue, secondary = Color.Red)
            val lyric = colors.lyricHighlight
            assertEquals(lyric.red, lyric.green, 0f)
            assertEquals(lyric.red, lyric.blue, 0f)
            assertEquals(1f, lyric.alpha, 0f)
            assertTrue(if (dark) lyric.luminance() > 0.9f else lyric.luminance() < 0.03f)
            assertEquals(if (dark) Color.White else Color.Black, colors.played)
        }
    }

    private fun withPreview(engine: UiEngine, test: DialogTestHost.() -> Unit) {
        val cover = ImageBitmap(24, 24)
        withDialogs(engine, content = {
            if (!closed) {
                BackHandler { closed = true }
                MusicPreviewScreen(
                    song = song,
                    cover = cover,
                    playback = playback,
                    timeline = timeline,
                    lyricsFailed = false,
                    initialStyle = style,
                    onStyleChange = { style = it },
                    onClose = { closed = true },
                )
            }
        }, test = test)
    }

    private fun checkPreview(engine: UiEngine) = withPreview(engine) {
        assertTrue(texts().toString(), texts().containsAll(listOf(song.title, "Reading", "Translation text")))
        val root = activity.requireViewById<ViewGroup>(android.R.id.content)
        fun bounds(label: String) = findLabel(label).boundsInRoot
        val title = bounds(song.title)
        val artist = bounds(song.artist)
        val art = bounds(activity.getString(R.string.cd_cover))
        val track = bounds(activity.getString(R.string.lyrics_preview_position))
        val lyric = findLabel("First line")
        val row = generateSequence(lyric) { it.parent }.first { SemanticsActions.OnClick in it.config }.boundsInRoot
        assertEquals(art.left, track.left, 0.5f)
        assertEquals(track.left, lyric.boundsInRoot.left, 0.5f)
        assertTrue(row.left < track.left && row.right > track.right)
        assertEquals(track.left - row.left, row.right - track.right, 0.5f)
        assertTrue(art.right < title.left)
        assertTrue(title.bottom <= artist.top)
        assertEquals(title.left, artist.left, 0.5f)
        assertTrue(title.right <= bounds(activity.getString(R.string.cd_more_actions)).left)
        assertFalse(activity.getString(R.string.action_copy_lyrics) in labels())
        assertEquals(1, labels().count { it == activity.getString(R.string.menu_play_music) })
        playback.seekTo(6_000L)
        frames()
        assertEquals(track.left, bounds("Second line").left, 0.5f)
        assertEquals(track.left, bounds("Translation text").left, 0.5f)
        click(activity.getString(R.string.playback_follow_line))
        frames()
        assertEquals(6_000L, playback.positionMs)

        timeline = LyricsPreviewTimeline.parse("Unscheduled words")
        frames()
        assertEquals(track.left, bounds("Unscheduled words").left, 0.5f)
        assertFalse(activity.getString(R.string.playback_follow_line) in labels())
        assertTrue(activity.getString(R.string.playback_lyrics_settings) in labels())
        assertFalse(activity.getString(R.string.offset_adjust_hint) in labels())
        timeline = LyricsPreviewTimeline.parse("")
        frames()
        assertTrue(activity.getString(R.string.lyrics_empty) in texts())
        assertFalse(activity.getString(R.string.playback_lyrics_settings) in labels())
        openMore()
        val options = nodes(includeMenu = true).flatMap {
            it.config.getOrNull(SemanticsProperties.Text).orEmpty()
        }.map { it.text }
        assertFalse(activity.getString(R.string.playback_lyrics_settings) in options)
        assertFalse(activity.getString(R.string.playback_follow_line) in options)
        assertFalse(activity.getString(R.string.group_replay_gain) in options)
        assertFalse(root.descendants.any { it.keepScreenOn })
        choose(R.string.playback_keep_awake)
        assertTrue(root.descendants.any { it.keepScreenOn })
        openMore()
        choose(R.string.playback_allow_sleep)
        assertFalse(root.descendants.any { it.keepScreenOn })
        openMore()
        choose(R.string.playback_keep_awake)
        openMore()
        choose(R.string.playback_end)
        assertTrue(closed)
        assertFalse(root.descendants.any { it.keepScreenOn })
    }

    private fun checkLyricsSettings(engine: UiEngine) = withPreview(engine) {
        playback.seekTo(6_000L)
        frames()
        click(activity.getString(R.string.playback_lyrics_settings))
        frames()
        assertFalse(activity.getString(R.string.action_reset) in labels())

        val lyrics = listOf("Second line", "Reading", "Translation text")
        fun textStyles() = nodes().flatMap { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            results
        }.associate { it.layoutInput.text.text to it.layoutInput.style }
        fun checkWeight(expected: FontWeight) {
            val layouts = textStyles()
            for (text in lyrics) assertEquals(text, expected, layouts.getValue(text).fontWeight)
        }

        val initial = textStyles()
        checkWeight(FontWeight.Bold)

        // 重新创建播放页时，已保存的外观设置可能晚于首帧到达。
        style = style.copy(font = PlaybackLyricsFont.MONOSPACE)
        frames(5)
        val restored = textStyles()
        for (text in lyrics) assertEquals(text, FontFamily.Monospace, restored.getValue(text).fontFamily)

        val families = mapOf(
            PlaybackLyricsFont.SERIF to FontFamily.Serif,
            PlaybackLyricsFont.MONOSPACE to FontFamily.Monospace,
            PlaybackLyricsFont.DEFAULT to initial.getValue(lyrics.first()).fontFamily,
        )
        for ((font, family) in families) {
            val name = activity.getString(font.labelRes)
            assertEquals(name, family, initial.getValue(name).fontFamily)
            click(name)
            frames(5)
            assertEquals(font, style.font)
            val layouts = textStyles()
            for (text in lyrics) assertEquals(text, family, layouts.getValue(text).fontFamily)
            checkWeight(FontWeight.Bold)
        }

        // 较早的保存结果晚于用户切回默认字体，不能影响当前排版或下一次提交。
        style = style.copy(font = PlaybackLyricsFont.MONOSPACE)
        frames(5)
        val current = textStyles()
        for (text in lyrics) assertEquals(text, initial.getValue(text).fontFamily, current.getValue(text).fontFamily)

        click(activity.getString(R.string.playback_bold))
        frames(5)
        assertEquals(PlaybackLyricsFont.DEFAULT, style.font)
        assertFalse(style.bold)
        checkWeight(FontWeight.Normal)
        click(activity.getString(R.string.playback_bold))
        frames(5)
        assertTrue(style.bold)
        checkWeight(FontWeight.Bold)

        val size = nodes().single {
            val range = it.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)
            range?.range == 16f..36f && SemanticsActions.SetProgress in it.config
        }
        assertTrue(size.config[SemanticsActions.SetProgress].action!!.invoke(25f))
        frames(5)
        assertEquals(25, style.sizeSp)
        click(activity.getString(R.string.translation))
        frames(6)
        assertFalse(style.translation)
        pressBack()
        frames()
        assertFalse(closed)
        assertTrue("Second line" in texts())
        assertFalse("Translation text" in texts())
        assertTrue("Reading" in texts())
    }

    private fun DialogTestHost.labels() = nodes().flatMap {
        it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }

    private fun DialogTestHost.openMore() {
        click(activity.getString(R.string.cd_more_actions))
        frames()
    }

    private fun DialogTestHost.choose(id: Int) {
        val label = activity.getString(id)
        val item = nodes(includeMenu = true).lastOrNull {
            it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text == label }
        } ?: error("Missing menu item $label")
        click(item)
        frames()
    }

    private fun DialogTestHost.checkPlaybackProgress(root: ViewGroup, nodes: List<SemanticsNode>) {
        val seek = nodes.single { SemanticsActions.SetProgress in it.config }
        val track = seek.boundsInRoot
        fun timeBounds(text: String) = nodes.single {
            it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { value -> value.text == text }
        }.boundsInRoot
        val elapsed = timeBounds("00:00")
        val duration = timeBounds("00:12")
        val play = activity.getString(R.string.menu_play_music)
        val button = nodes.single {
            play in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        }.boundsInRoot
        assertEquals(48f, track.height, 1f)
        assertEquals(track.top + 33f, elapsed.top, 1f)
        assertEquals(elapsed.top, duration.top, 1f)
        assertEquals(track.left, elapsed.left, 1f)
        assertEquals(track.right, duration.right, 1f)
        assertTrue(button.top >= maxOf(elapsed.bottom, duration.bottom))
        assertEquals("00:00 / 00:12", seek.config[SemanticsProperties.StateDescription])
        assertEquals(0f..1f, seek.config[SemanticsProperties.ProgressBarRangeInfo].range)
        assertTrue(seek.config[SemanticsActions.SetProgress].action!!.invoke(0.5f))
        frames()
        assertEquals(6_000L, playback.positionMs)
        assertTrue("00:06" in texts())

        var downTime = 0L
        fun touch(action: Int, fraction: Float, dy: Float = 0f) {
            val now = SystemClock.uptimeMillis()
            if (action == MotionEvent.ACTION_DOWN) downTime = now
            val event = MotionEvent.obtain(
                downTime, now, action, track.left + track.width * fraction, track.center.y + dy, 0,
            )
            try {
                root.getChildAt(0).dispatchTouchEvent(event)
            } finally {
                event.recycle()
            }
            frames(3)
        }

        // 截取相同时间的文字和已播轨道中心，拖动只改变厚度。
        fun timeLabels(): Bitmap {
            val top = elapsed.top.toInt()
            val image = Bitmap.createBitmap(track.width.toInt(), elapsed.height.toInt(), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(image)
            canvas.translate(-track.left, -top.toFloat())
            root.getChildAt(0).draw(canvas)
            return image
        }
        fun assertTrackColor() {
            val sample = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(sample)
            canvas.translate(-(track.left + track.width / 8), -track.center.y)
            root.getChildAt(0).draw(canvas)
            val color = if (engine == UiEngine.SALT) Color.White else Color.Black
            assertEquals(color.toArgb(), sample.getPixel(0, 0))
            sample.recycle()
        }
        val idleLabels = timeLabels()
        assertTrackColor()
        // 播放到一半时从四分之一处起拖。只预览相对位移，松手才提交。
        touch(MotionEvent.ACTION_DOWN, 0.25f)
        assertTrue("00:06" in texts())
        touch(MotionEvent.ACTION_MOVE, 0.5f)
        assertFalse("00:06" in texts())
        assertTrue("00:09" in texts())
        assertEquals(6_000L, playback.positionMs)
        assertTrackColor()
        touch(MotionEvent.ACTION_MOVE, 0.25f)
        val draggingLabels = timeLabels()
        assertTrue(idleLabels.sameAs(draggingLabels))
        idleLabels.recycle()
        draggingLabels.recycle()
        touch(MotionEvent.ACTION_MOVE, 0.125f)
        assertTrue("00:04" in texts())
        assertEquals(6_000L, playback.positionMs)
        touch(MotionEvent.ACTION_UP, 0.125f)
        assertEquals(4_500L, playback.positionMs)

        touch(MotionEvent.ACTION_DOWN, 0.75f)
        touch(MotionEvent.ACTION_MOVE, 0.5f)
        assertTrue("00:01" in texts())
        touch(MotionEvent.ACTION_CANCEL, 0.5f)
        assertTrue("00:04" in texts())
        assertEquals(4_500L, playback.positionMs)

        touch(MotionEvent.ACTION_DOWN, 0.75f)
        touch(MotionEvent.ACTION_MOVE, 0.75f, dy = -32f)
        touch(MotionEvent.ACTION_UP, 0.75f, dy = -32f)
        assertEquals(4_500L, playback.positionMs)

        touch(MotionEvent.ACTION_DOWN, 0.75f)
        assertEquals(4_500L, playback.positionMs)
        touch(MotionEvent.ACTION_UP, 0.75f)
        assertEquals(9_000L, playback.positionMs)
        assertTrue("00:09" in texts())
    }
}
