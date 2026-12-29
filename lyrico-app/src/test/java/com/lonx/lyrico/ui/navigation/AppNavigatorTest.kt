package com.lonx.lyrico.ui.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import com.lonx.lyrico.data.song.search.LyricsSearchResult
import com.lonx.lyrico.platform.audio.PlaybackGain
import com.lonx.lyrico.ui.playback.PreviewSong
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigatorTest {
    private val root = AppPage(LibraryHomeDestination)
    private val stack = NavBackStack(root)
    private val pending = mutableStateOf<EditorResult?>(null)

    private val audio = SearchAudio()
    private fun current() = AppNavigator(stack, stack.last(), pending, audio, NavigationGate(cooldownMs = 0))

    @Test
    fun searchAudioBelongsOnlyToTheOpeningPageAndNeverCarriesEditorLyrics() {
        val song = PreviewSong("content://local/1", "Draft", "Singer", "Album", 1200, null, "Unsaved")
        current().navigate(EditMetadataDestination(song.uri))
        current().navigate(SearchResultsDestination("Draft"), song)
        val first = current()
        assertEquals(song.copy(draftLyrics = null), first.searchAudio)
        first.back()
        current().navigate(SearchLyricsDestination("Draft", "", "", ""), song.copy(uri = "other"))
        assertNull(first.searchAudio)
        assertNull(current().searchAudio)
    }

    @Test
    fun bothSearchModesRestorePlaybackWithoutSerializingArtworkOrLyrics() {
        val song = PreviewSong(
            uri = "content://music/a%2Fb#1", title = "Draft", artist = "Singer", album = "Album",
            durationMs = 123_456L, cover = "unsaved-cover", draftLyrics = "unsaved-lyrics",
            gain = PlaybackGain("-5 dB", null, null, null),
        )
        current().navigate(EditMetadataDestination(song.uri))
        for (route in listOf(SearchResultsDestination("keyword"), SearchLyricsDestination("Draft", "", "", ""))) {
            current().navigate(route, song)
            val encoded = Json.encodeToString(stack)
            assertFalse(encoded.contains("unsaved-cover"))
            assertFalse(encoded.contains("unsaved-lyrics"))
            val restored = Json.decodeFromString<NavBackStack<AppPage>>(encoded)
            val rotated = AppNavigator(restored, restored.last(), pending, audio)
            assertEquals(song.copy(draftLyrics = null), rotated.searchAudio)
            val restarted = AppNavigator(restored, restored.last(), pending, SearchAudio())
            assertEquals(song.copy(cover = null, draftLyrics = null, gain = null), restarted.searchAudio)
            restarted.back()
            assertNull(restarted.searchAudio)
            current().back()
        }
    }

    @Test
    fun restoredSearchRequiresMatchingAudioAndTheOriginalEditor() {
        val song = PreviewSong("content://music/1", "Title", "Singer", "Album", 1234L, null)
        val editor = EditMetadataDestination(song.uri)
        current().navigate(editor)
        val search = SearchResultsDestination("Title")
        fun restore(): NavBackStack<AppPage> = Json.decodeFromString(Json.encodeToString(stack))
        fun restoredAudio(restored: NavBackStack<AppPage>) =
            AppNavigator(restored, restored.last(), pending, SearchAudio()).searchAudio

        current().navigate(search)
        assertNull(restoredAudio(restore()))
        current().back()
        current().navigate(search, song.copy(uri = "content://music/2"))
        assertNull(restoredAudio(restore()))
        current().back()
        current().navigate(SearchCoverDestination("Title"), song)
        assertNull(restoredAudio(restore()))
        current().back()
        current().navigate(search, song)
        val restored = restore()
        val index = restored.lastIndex - 1
        restored[index] = restored[index].copy(destination = EditMetadataDestination("content://music/2"))
        assertNull(restoredAudio(restored))
        restored[index] = AppPage(editor)
        assertNull(restoredAudio(restored))
    }

    @Test
    fun artistAlbumRoundTripRestoresTheSameEntryAndIgnoresStaleCallbacks() {
        val home = current()
        home.back()
        home.navigate(ArtistDetailDestination(4))
        home.navigate(AlbumDetailDestination(1))
        assertEquals(2, stack.size)
        val first = stack.last()
        current().navigate(AlbumDetailDestination(8))
        val album = current()
        album.navigate(ArtistDetailDestination(4))
        album.back()
        assertEquals(listOf(root, first), stack.toList())
        current().back()
        assertEquals(listOf(root), stack.toList())
    }

    @Test
    fun switchingArtistsOrAlbumsReplacesTheParentWithoutGrowingHistory() {
        current().navigate(LocalSearchDestination)
        val search = stack.last()
        for (startWithArtist in listOf(true, false)) {
            fun first(id: Long) = if (startWithArtist) ArtistDetailDestination(id) else AlbumDetailDestination(id)
            fun second(id: Long) = if (startWithArtist) AlbumDetailDestination(id) else ArtistDetailDestination(id)
            current().navigate(first(1))
            repeat(50) { step ->
                val parent = stack.last()
                current().navigate(second(step.toLong()))
                assertEquals(4, stack.size)
                val target = first(step + 2L)
                current().navigate(target)
                val top = stack.last()
                assertEquals(target, top.destination)
                assertNotEquals(parent.id, top.id)
                assertEquals(3, stack.size)
            }
            current().back()
            assertEquals(listOf(root, search), stack.toList())
        }
    }

    @Test
    fun reusesOrReplacesAnExistingDetailAcrossMultipleLevels() {
        current().navigate(LocalSearchDestination)
        val search = stack.last()
        val artist = ArtistDetailDestination(1)
        current().navigate(artist)
        val first = stack.last()
        for (target in listOf(artist, ArtistDetailDestination(2))) {
            current().navigate(AlbumDetailDestination(3))
            current().navigate(ArtistPosterFoldersDestination())
            val folders = current()
            folders.navigate(target)
            folders.back()
            val detail = stack.last()
            assertEquals(listOf(root, search, detail), stack.toList())
            assertEquals(target, detail.destination)
            if (target == artist) assertEquals(first.id, detail.id)
            else assertNotEquals(first.id, detail.id)
        }
        current().back()
        assertEquals(listOf(root, search), stack.toList())
    }

    @Test
    fun changingAnAlbumInPlaceReplacesOnlyTheTopEntry() {
        current().navigate(ArtistDetailDestination(1))
        val artist = stack.last()
        current().navigate(AlbumDetailDestination(2))
        val first = stack.last()
        current().navigate(AlbumDetailDestination(3))
        val second = stack.last()
        assertEquals(AlbumDetailDestination(3), second.destination)
        assertNotEquals(first.id, second.id)
        current().navigate(AlbumDetailDestination(3))
        assertEquals(listOf(root, artist, second), stack.toList())
    }

    @Test
    fun ordinaryRoutesKeepTheirHistoryEvenWhenAnEarlierEntryMatches() {
        val editor = EditMetadataDestination("content://songs/1")
        current().navigate(editor)
        val first = stack.last()
        current().navigate(EditFieldSettingsDestination())
        current().navigate(FieldSongsDestination("artist"))
        val history = stack.toList()
        current().navigate(editor)
        assertNotEquals(first, stack.last())
        current().back()
        assertEquals(history, stack.toList())
    }

    @Test
    fun savedStackPreservesExternalEditRequestAndUnescapedSearchArguments() {
        val pages = listOf(
            AppPage(EditMetadataDestination("content://dir/a%2Fb?x=2#1", externalEditRequestId = 42)),
            AppPage(SearchLyricsDestination("A / B", "艺人 + 🎵", "", "2023?", "zh-Hans")),
            AppPage(SearchResultsDestination(null)),
            AppPage(SearchCoverDestination("null")),
            AppPage(ArtistDetailDestination(7)),
            AppPage(AlbumDetailDestination(8)),
            AppPage(FieldSongsDestination("custom:foo", component = true)),
            AppPage(EditFieldSettingsDestination("artist")),
        )
        val stack = NavBackStack(*pages.toTypedArray())
        val encoded = Json.encodeToString(stack)
        assertEquals(pages, Json.decodeFromString<NavBackStack<AppPage>>(encoded).toList())
    }

    @Test
    fun cancelledAndStaleSearchCallbacksCannotChangeTheEditor() {
        current().navigate(EditMetadataDestination("file:///song"))
        val editor = current()
        editor.navigate(SearchCoverDestination("title"))
        val cancelled = current()
        cancelled.back()
        editor.navigate(SearchCoverDestination("title"))
        cancelled.returnCover("stale")
        assertNull(editor.editorResult)
        val cover = current()
        cover.returnCover("cover")
        cover.returnCover("twice")
        assertEquals(2, stack.size)
        assertEquals("cover", (editor.editorResult as EditorResult.Cover).url)
        assertNull(cover.editorResult)
        editor.consumeEditorResult()
        assertNull(editor.editorResult)
    }

    @Test
    fun bothSearchModesReturnMetadataToTheOpeningEditorOnly() {
        current().navigate(EditMetadataDestination("content://songs/2"))
        val editor = current()
        val value = LyricsSearchResult("Title", "Artist", null, "Lyrics", null, null, null)
        for (route in listOf(SearchResultsDestination("Title"), SearchLyricsDestination("Title", "Artist", "", ""))) {
            editor.navigate(route)
            current().returnMetadata(value)
            assertEquals(value, (editor.editorResult as EditorResult.Metadata).value)
            editor.consumeEditorResult()
            assertNull(pending.value)
        }
    }

    @Test
    fun navigationGateQueuesClicksDuringTransition() {
        var now = 0L
        val gate = NavigationGate(cooldownMs = 500) { now }
        fun gated() = AppNavigator(stack, stack.last(), pending, audio, gate)

        gated().navigate(SettingsDestination)
        assertEquals(2, stack.size)
        // 转场中点击返回排队不丢：栈暂不变，动画结束 release 后执行一次。
        gated().back()
        assertEquals(2, stack.size)
        now = 499
        gated().back()
        assertEquals(2, stack.size)
        gate.release()
        assertEquals(1, stack.size)
        // 重复点击只保留最新意图：排队两次进入，release 后只进一层。
        gate.markTransition()
        gated().navigate(SettingsDestination)
        gated().navigate(SettingsNetworkDestination())
        assertEquals(1, stack.size)
        gate.release()
        assertEquals(2, stack.size)
        assertEquals(SettingsNetworkDestination(), stack.last().destination)
        // 用户改主意手势返回：排队点击作废，release 不执行。
        gated().back()
        gate.clearPending()
        gate.release()
        assertEquals(2, stack.size)
        // 动画结束解除门控：静止页立即可点，不等冷却走完（防隔次失效）。
        gate.release()
        gated().back()
        assertEquals(1, stack.size)
        gate.release()
        gated().navigate(SettingsDestination)
        assertEquals(2, stack.size)
    }

    @Test
    fun idleSceneKeepsBelowPageComposedForScrollRestore() {
        val below = AppPage(LibraryHomeDestination)
        val top = AppPage(SettingsDestination)
        val stack = listOf(below, top)
        // 静止时下层页仍组合，返回后滚动位置停在点击前。
        assertEquals(below, idleBelowPage(stack, top))
        assertNull(idleBelowPage(stack, below))
        assertNull(idleBelowPage(listOf(top), top))
    }

    @Test
    fun stackChangeClassificationDrivesSceneStateMachine() {
        // 无变更不播转场。
        assertEquals(StackChange.None, classifyStackChange(listOf("a"), listOf("a")))
        // push 与单例替换新参数：新页进入。
        assertEquals(StackChange.Enter, classifyStackChange(listOf("a"), listOf("a", "b")))
        assertEquals(StackChange.Enter, classifyStackChange(listOf("a", "b"), listOf("a", "c")))
        assertEquals(StackChange.Enter, classifyStackChange(listOf("a", "b", "c"), listOf("a", "d")))
        // pop 与单例截断回已有页：旧顶页退出，播完才移除。
        assertEquals(StackChange.Exit, classifyStackChange(listOf("a", "b"), listOf("a")))
        assertEquals(StackChange.Exit, classifyStackChange(listOf("a", "b", "c"), listOf("a")))
        // 无法归类的重排直接落静止态，不叠页。
        assertEquals(StackChange.Snap, classifyStackChange(listOf("a", "b"), listOf("b", "a")))
    }

    @Test
    fun predictiveBackInterruptingEnterResumesFromCurrentOffset() {
        // 静止态手势返回：进度原样驱动退出。
        assertEquals(0f, predictiveExitProgress(0f, 0f), 0.001f)
        assertEquals(0.5f, predictiveExitProgress(0f, 0.5f), 0.001f)
        assertEquals(1f, predictiveExitProgress(0f, 1f), 0.001f)
        // 进入动画播到 1/4（上层位移 3/4）时立刻手势返回：
        // 退出进度从 3/4 接续，手势全程映射到 [3/4, 1]，不跳变、不漏返回。
        assertEquals(0.75f, predictiveExitProgress(0.75f, 0f), 0.001f)
        assertEquals(0.875f, predictiveExitProgress(0.75f, 0.5f), 0.001f)
        assertEquals(1f, predictiveExitProgress(0.75f, 1f), 0.001f)
        // 手势进度单调不减，取消回 0 即回到打断处恢复进入。
        var previous = predictiveExitProgress(0.75f, 0f)
        for (step in 1..10) {
            val current = predictiveExitProgress(0.75f, step / 10f)
            assertTrue(current >= previous)
            previous = current
        }
    }
}
