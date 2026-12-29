@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.playback

import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.lyrics.formatLyricsOffset
import com.lonx.lyrico.ui.components.plugin.PluginIconFrame
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.MiuixSheetCard
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.RoundedColumnType
import com.moriafly.salt.ui.SaltTheme
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CandidateSource(
    session: LyricsAudition.Candidate,
    localTitle: String,
    body: TextStyle,
    colors: PlaybackColors,
    editing: Boolean,
) {
    val current = session.selected
    val choices = session.choices.orEmpty()
    val canSwitch = choices.size > 1 && !editing
    val index = remember(choices, current) {
        val selectedKey = current.resultKey
        choices.indexOfFirst { it.resultKey == selectedKey }
    }
    var show by remember(session) { mutableStateOf(false) }
    val switch = stringResource(R.string.audition_switch)
    val source = current.pluginName.ifBlank { current.pluginId }
    val version = current.title.takeIf { it.isNotBlank() && it != localTitle } ?: current.album
    val secondary = lerp(colors.text, colors.secondary, 0.8f)
    val details = body.copy(color = secondary, fontSize = 13.sp, lineHeight = 19.sp, fontFeatureSettings = "tnum")
    val pillBackground = lerp(colors.background, colors.text, if (colors.dark) 0.09f else 0.055f)
    val interaction = if (canSwitch) {
        Modifier.clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button) { show = true }
            .semantics { contentDescription = switch }
    } else Modifier
    Row(
        Modifier.fillMaxWidth().padding(horizontal = PlaybackContentInset)
            .then(interaction)
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SourceIcon(session.sourceIcons[current.pluginId], secondary)
        BoxWithConstraints(Modifier.weight(1f)) {
            val showVersion = session.pending == null && version.isNotBlank()
            val nameWidth = if (showVersion) maxWidth * 0.6f else maxWidth
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(
                    if (session.pending != null) stringResource(R.string.lyrics_loading) else source,
                    Modifier.widthIn(max = nameWidth).alignByBaseline(),
                    style = body.copy(color = colors.text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (showVersion) {
                    BasicText(
                        version, Modifier.alignByBaseline(), style = details,
                        maxLines = 1, overflow = TextOverflow.MiddleEllipsis,
                    )
                }
            }
        }
        if (!editing && session.lyrics.offsetMs != 0L && session.pending == null) {
            BasicText(formatLyricsOffset(session.lyrics.offsetMs), style = details, maxLines = 1)
        }
        if (choices.size > 1) {
            Row(
                Modifier.clip(RoundedCornerShape(50))
                    .background(pillBackground)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (index >= 0) {
                    BasicText(
                        "${index + 1} / ${choices.size}",
                        style = details.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = if (canSwitch) colors.text else colors.text.copy(alpha = 0.35f),
                        ),
                        maxLines = 1,
                    )
                }
                Image(
                    LucideIcons.ChevronsUpDown, null, Modifier.size(14.dp),
                    colorFilter = ColorFilter.tint(if (canSwitch) colors.text else colors.text.copy(alpha = 0.3f)),
                )
            }
        }
    }
    if (!canSwitch) return
    ActionBottomSheet(
        show = show, title = switch, onDismissRequest = { show = false },
        scrollContent = false, enableNestedScroll = false,
    ) {
        CandidateList(session, choices, colors) { song ->
            session.select(song)
            show = false
        }
    }
}

@Composable
private fun SourceIcon(path: String?, tint: Color) {
    PluginIconFrame(path, contentDescription = null, size = 20.dp, background = Color.Transparent) {
        Image(LucideIcons.Captions, null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(tint))
    }
}

@Composable
private fun CandidateList(
    session: LyricsAudition.Candidate,
    choices: List<SongSearchResult>,
    colors: PlaybackColors,
    onSelect: (SongSearchResult) -> Unit,
) {
    val salt = LocalUiEngine.current == UiEngine.SALT
    val accent = if (salt) SaltTheme.colors.highlight else MiuixTheme.colorScheme.primary
    val background = if (salt) SaltTheme.colors.background else BottomSheetDefaults.backgroundColor()
    val headerColor = lerp(background, colors.text, if (colors.dark) 0.15f else 0.07f)
    val groups = remember(choices) { choices.groupBy { it.pluginId } }
    val current = session.selected
    val selectedKey = current.resultKey
    val headerHeight = 40.dp
    val spacing = if (salt) 0.dp else 8.dp
    val initialIndex = remember(groups, selectedKey) {
        // 每个来源的吸顶标题也占一个列表位置。
        val preceding = groups.entries.takeWhile { it.key != current.pluginId }.sumOf { it.value.size + 1 }
        val within = groups[current.pluginId]?.indexOfFirst { it.resultKey == selectedKey } ?: return@remember 0
        preceding + 1 + within
    }
    LazyColumn(
        Modifier.fillMaxWidth().heightIn(max = 420.dp)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        state = rememberLazyListState(
            initialFirstVisibleItemIndex = initialIndex,
            initialFirstVisibleItemScrollOffset = -with(LocalDensity.current) { (headerHeight + spacing).roundToPx() },
        ),
        contentPadding = PaddingValues(bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        groups.forEach { (pluginId, songs) ->
            stickyHeader(key = "source:$pluginId") {
                Row(
                    Modifier.fillMaxWidth()
                        // 仅覆盖列表层，圆角外露出弹层本身，滑过的候选文字不会从角落透出。
                        .graphicsLayer { blendMode = BlendMode.Src }
                        .semantics { heading() }
                        // 吸顶时挡住下方候选的点击，拖动仍由列表处理。
                        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                        .padding(horizontal = if (salt) SaltTheme.dimens.padding else 0.dp)
                        .background(headerColor, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp).heightIn(min = headerHeight),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SourceIcon(session.sourceIcons[pluginId], colors.secondary)
                    BasicText(
                        songs.first().pluginName.ifBlank { pluginId },
                        style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            items(songs, key = SongSearchResult::resultKey) { song ->
                val row: @Composable () -> Unit = {
                    CandidateRow(song, song.resultKey == selectedKey, session.offsetFor(song), colors.text, accent) {
                        onSelect(song)
                    }
                }
                if (salt) {
                    RoundedColumn(type = RoundedColumnType.InList) { row() }
                } else {
                    MiuixSheetCard(Modifier.fillMaxWidth()) { row() }
                }
            }
        }
    }
}

@Composable
private fun CandidateRow(
    song: SongSearchResult,
    selected: Boolean,
    offset: Long,
    text: Color,
    accent: Color,
    onSelect: () -> Unit,
) {
    val detail = TextStyle(color = text.copy(alpha = 0.65f), fontSize = 13.sp, fontFeatureSettings = "tnum")
    Column(
        Modifier.fillMaxWidth()
            .then(if (selected) Modifier.background(accent.copy(alpha = 0.12f)) else Modifier)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                song.title.ifBlank { song.id }, Modifier.weight(1f),
                style = TextStyle(color = text, fontSize = 16.sp, fontWeight = FontWeight.Medium),
                maxLines = 1, overflow = TextOverflow.MiddleEllipsis,
            )
            if (selected) Image(LucideIcons.Check, null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(accent))
            if (offset != 0L) BasicText(formatLyricsOffset(offset), style = detail.copy(color = accent))
            if (song.duration > 0L) BasicText(DateUtils.formatElapsedTime(song.duration / 1_000L), style = detail)
        }
        if (song.artist.isNotBlank()) {
            BasicText(song.artist, style = detail, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (song.album.isNotBlank()) {
            BasicText(song.album, style = detail, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
