package com.lonx.lyrico.ui.screens.playback.lyrics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.domain.lyrics.LyricsPreviewVoice
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

private const val INACTIVE_LYRIC_ALPHA = 0.48f
internal const val LYRIC_FADE_LEAD_MS = 160L
internal val LyricPressPadding = 10.dp
private val LyricRowShape = RoundedCornerShape(12.dp)

@Composable
internal fun SyncedLyrics(
    timeline: LyricsPreviewTimeline,
    positionMs: () -> Long,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    onSeek: ((Long) -> Unit)?,
    showRomanization: Boolean,
    showTranslation: Boolean,
    textStyle: TextStyle,
    secondaryStyle: TextStyle,
    textColor: Color,
    activeColor: Color,
    modifier: Modifier = Modifier,
    showRuby: Boolean = true,
    followRequest: Int = 0,
) {
    val timed = timeline.hasTiming
    val canSeek = timed && onSeek != null
    val pressIndication = ripple(color = activeColor)
    val restingColor = if (timed) textColor.copy(alpha = textColor.alpha * INACTIVE_LYRIC_ALPHA) else textColor
    val clock by rememberUpdatedState(positionMs)
    val anchor by remember(timeline) {
        derivedStateOf { if (timed) timeline.lineIndex(clock()).coerceAtLeast(0) else 0 }
    }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = anchor)
    val motion = remember(timeline) { LyricScrollMotion() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val motionScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    val reduceMotion = motionScale == 0f
    val accessibility = LocalAccessibilityManager.current
    val dragging by list.interactionSource.collectIsDraggedAsState()
    var browsing by remember(timeline, followRequest) { mutableStateOf(false) }
    LaunchedEffect(timeline, dragging, isPlaying, isScrubbing, followRequest) {
        if (!timed) return@LaunchedEffect
        when {
            isScrubbing -> browsing = false
            dragging -> browsing = true
            browsing && isPlaying -> {
                // 手指抬起后列表可能仍在惯性滑动，等它停稳再开始计时。
                snapshotFlow { list.isScrollInProgress }.first { !it }
                delay(accessibility?.calculateRecommendedTimeoutMillis(
                    3_000L, containsText = true, containsControls = true, containsIcons = false,
                ) ?: 3_000L)
                browsing = false
            }
        }
    }
    BoxWithConstraints(modifier) {
        val viewportHeight = constraints.maxHeight
        var wrappedTop by remember(timeline, constraints, textStyle, showRuby, anchor) { mutableStateOf<Int?>(null) }
        val wrapped by rememberUpdatedState(wrappedTop?.let { anchor to it })
        val scrubbing by rememberUpdatedState(isScrubbing)
        LaunchedEffect(
            dragging, browsing, motionScale, timeline,
            constraints, textStyle, secondaryStyle, showRuby, showRomanization, showTranslation,
        ) {
            if (!timed || dragging || browsing) return@LaunchedEffect
            motion.follow(list, motionScale) {
                val index = anchor
                // 时钟可能先于新行排版更新，上一句的折行位置不能带到下一句。
                val top = wrapped?.takeIf { it.first == index }?.second
                timeline.scrollTarget(index, top, if (scrubbing && !reduceMotion) clock() else null)
            }
        }
        val minHeight = 40.dp
        val padding = if (timed) {
            val top = maxHeight * 0.27f
            PaddingValues(top = top, bottom = (maxHeight - top - minHeight).coerceAtLeast(0.dp))
        } else {
            PaddingValues(vertical = maxHeight * 0.075f)
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), state = list, contentPadding = padding) {
            itemsIndexed(timeline.lines) { index, line ->
                val centered = line.voice == LyricsPreviewVoice.Group
                val second = line.voice == LyricsPreviewVoice.Second
                val right = second != rtl
                val align = when {
                    centered -> Alignment.CenterHorizontally
                    second -> Alignment.End
                    else -> Alignment.Start
                }
                val paragraph = when {
                    centered -> TextAlign.Center
                    right -> TextAlign.Right
                    else -> TextAlign.Left
                }
                val pivotX = if (centered) 0.5f else if (right) 1f else 0f
                val inset = if (timeline.isDuet && !centered) 18.dp else 0.dp
                val mainActive by remember(timeline, index) {
                    derivedStateOf { timeline.isTrackActive(index, clock()) }
                }
                val hasTimedDetails = line.details.any { it.startMs != null }
                val active = if (hasTimedDetails) {
                    remember(timeline, index, showRomanization, showTranslation) {
                        derivedStateOf { timeline.isRowActive(index, clock(), showRomanization, showTranslation) }
                    }.value
                } else mainActive
                // 提前淡出只影响显示，滚动和重播仍按实际起点切句。
                val fadeStartMs = timeline.highlightEndMs(index, fadeLeadMs = LYRIC_FADE_LEAD_MS)
                val fading = active && !reduceMotion &&
                    remember(fadeStartMs) { derivedStateOf { clock() >= fadeStartMs } }.value
                val emphasis = lyricEmphasis(active && !fading, scrubbing = isScrubbing, immediate = reduceMotion || !timed)
                val mainEmphasis = if (hasTimedDetails) {
                    lyricEmphasis(mainActive && !fading, scrubbing = isScrubbing, immediate = reduceMotion)
                } else emphasis
                val seek = if (!canSeek) Modifier else Modifier.clickable(
                    interactionSource = null, indication = pressIndication,
                ) {
                    browsing = false
                    onSeek(line.startMs)
                }
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .graphicsLayer {
                            translationY = motion.shift(index)
                            shape = LyricRowShape
                            clip = canSeek
                        }
                        .semantics { if (timed) selected = active }.then(seek)
                        .padding(horizontal = LyricPressPadding)
                        .graphicsLayer {
                            val focus = if (timed) emphasis.value.coerceIn(0f, 1f) else 1f
                            transformOrigin = TransformOrigin(pivotX, 0.5f)
                            scaleX = if (reduceMotion) 1f else 0.945f + focus * 0.055f
                            scaleY = scaleX
                        }
                        .padding(start = if (second) inset else 0.dp, end = if (second) 0.dp else inset)
                        .heightIn(min = if (line.text.isBlank()) 0.dp else minHeight)
                        .padding(vertical = if (line.isBackground) 2.dp else 5.dp),
                    horizontalAlignment = align,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val secondary = secondaryStyle.copy(textAlign = paragraph)
                    if (line.text.isNotBlank()) {
                        val body = if (line.isBackground) secondary else textStyle.copy(textAlign = paragraph)
                        val ruby = showRuby && line.ruby.isNotEmpty()
                        val mainTime = lyricDrawingTime(positionMs, line.endMs, mainActive)
                        val main: @Composable (Boolean) -> Unit = { reading ->
                            SyncedLyricText(
                                line.text, line.words, mainTime, mainEmphasis, body,
                                textColor = restingColor, activeColor = activeColor,
                                active = mainActive, ruby = if (reading) line.ruby else emptyList(),
                                liftWords = !reduceMotion,
                                viewportHeight = viewportHeight,
                                onWrappedLine = if (timed && index == anchor && reading == ruby) {
                                    { top -> wrappedTop = top }
                                } else null,
                            )
                        }
                        if (reduceMotion || line.ruby.isEmpty()) {
                            main(ruby)
                        } else {
                            // 正文基线贴底，切换时只对两种排版结果做过渡，避免每帧重排字和注音。
                            AnimatedContent(
                                targetState = ruby,
                                contentAlignment = when {
                                    centered -> Alignment.BottomCenter
                                    second -> Alignment.BottomEnd
                                    else -> Alignment.BottomStart
                                },
                                transitionSpec = {
                                    (fadeIn(tween(155)) togetherWith fadeOut(tween(120))).using(
                                        SizeTransform(clip = false) { _, _ ->
                                            spring(dampingRatio = 0.74f, stiffness = 340f)
                                        },
                                    )
                                },
                                label = "lyric-reading",
                            ) { reading -> main(reading) }
                        }
                    }
                    for (detail in line.details) {
                        LyricDetail(detail.isVisible(showRomanization, showTranslation), reduceMotion) {
                            val independent = detail.startMs != null
                            val detailActive = if (independent) {
                                remember(timeline, index, detail) {
                                    derivedStateOf { timeline.isTrackActive(index, clock(), detail) }
                                }.value
                            } else active
                            val detailEmphasis = if (independent) {
                                lyricEmphasis(detailActive && !fading, scrubbing = isScrubbing, immediate = reduceMotion)
                            } else emphasis
                            val detailTime = lyricDrawingTime(positionMs, detail.endMs, detailActive)
                            SyncedLyricText(
                                detail.text, detail.words, detailTime, detailEmphasis, secondary,
                                textColor = restingColor.copy(alpha = restingColor.alpha * 0.94f),
                                activeColor = activeColor.copy(alpha = activeColor.alpha * 0.94f),
                                active = detailActive, liftWords = !reduceMotion,
                            )
                        }
                    }
                }
            }
        }
    }
}

// 各轨扫亮后停在自己的结束帧，保持高亮时无需继续逐帧绘制。回拖后恢复跟随播放时钟。
@Composable
private fun lyricDrawingTime(positionMs: () -> Long, endMs: Long?, active: Boolean): () -> Long {
    if (!active || endMs == null) return positionMs
    val clock by rememberUpdatedState(positionMs)
    val finished by remember(endMs) { derivedStateOf { clock() >= endMs } }
    return if (finished) ({ endMs }) else positionMs
}

@Composable
private fun lyricEmphasis(active: Boolean, scrubbing: Boolean, immediate: Boolean): State<Float> {
    val target = if (active) 1f else 0f
    if (immediate) return rememberUpdatedState(target)
    return animateFloatAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = 1f,
            stiffness = if (scrubbing) 720f else if (active) 126f else 235f,
        ),
        label = "lyric-emphasis",
    )
}

@Composable
private fun LyricDetail(
    visible: Boolean,
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    if (reduceMotion) {
        if (visible) content()
        return
    }
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 350f), expandFrom = Alignment.Top,
        ) + fadeIn(tween(175)),
        exit = shrinkVertically(
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f), shrinkTowards = Alignment.Top,
        ) + fadeOut(tween(145)),
    ) {
        content()
    }
}
