package com.lonx.lyrico.ui.components.bar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.message.messageTopBar
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopAppBarInsetsPadding
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalTopBarBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
internal val LocalTopBarInsets = staticCompositionLocalOf { false }
internal val LocalGlassTopBar = staticCompositionLocalOf { false }
private val LocalPageBarBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
private val LocalTopBarHeight = staticCompositionLocalOf<TopBarHeight?> { null }

private class TopBarHeight {
    var minimum by mutableStateOf(0.dp)
        private set

    fun include(height: Dp) {
        if (height > minimum) minimum = height
    }
}

/** Adapts native compact and glass bars while keeping page-owned actions and scroll state. */
@Composable
internal fun MiuixTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.surface,
    titleColor: Color = MiuixTheme.colorScheme.onSurface,
    subtitle: String = "",
    subtitleColor: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: PageScrollBehavior? = null,
    defaultWindowInsetsPadding: Boolean = true,
    titlePadding: Dp = TopAppBarDefaults.TitlePadding,
    navigationIconPadding: Dp = TopAppBarDefaults.NavigationIconPadding,
    actionIconPadding: Dp = TopAppBarDefaults.ActionIconPadding,
    centerObstructionStart: Dp = Dp.Unspecified,
    titleAlpha: () -> Float = { 1f },
    retainHeight: Boolean = true,
    contentOwnsCollapse: Boolean = false,
    bottomContent: @Composable () -> Unit = {},
) {
    // A compact native bar resets the height limit owned by a collapsing cover.
    val nativeScrollBehavior = scrollBehavior?.nativeBehavior?.takeUnless { contentOwnsCollapse }
    val backdrop = LocalTopBarBackdrop.current
    val effect = LocalUiAppearance.current.miuixTopBar
    val applyInsets = LocalTopBarInsets.current
    val height = LocalTopBarHeight.current
    val density = LocalDensity.current
    val barModifier = if (!retainHeight || height == null) modifier else modifier
        .heightIn(min = height.minimum)
        .onSizeChanged { height.include(with(density) { it.height.toDp() }) }
    if (effect != MiuixTopBarEffect.STANDARD && backdrop != null) {
        CompositionLocalProvider(LocalGlassTopBar provides true) {
            GlassTopAppBar(
                title = title,
                titleAlpha = titleAlpha,
                isContentScrolled = scrollBehavior?.isContentScrolled?.invoke() ?: false,
                subtitle = subtitle,
                modifier = barModifier,
                contentModifier = if (applyInsets || defaultWindowInsetsPadding) Modifier.scaffoldTopAppBarInsetsPadding() else Modifier,
                expandable = false,
                progressiveBlur = effect == MiuixTopBarEffect.GLASS_BLUR,
                backdrop = backdrop,
                defaultWindowInsetsPadding = false,
                scrollBehavior = nativeScrollBehavior,
                centerObstructionStart = centerObstructionStart,
                navigationIcon = navigationIcon,
                actions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                },
                bottomContent = bottomContent,
            )
        }
    } else {
        // Dropdowns anchored to the original bar must not inherit the page's glass surface.
        val blurBackdrop = LocalPageBarBackdrop.current
        val barColor = if (blurBackdrop != null) Color.Transparent else if (applyInsets) MiuixTheme.colorScheme.surface else color
        CompositionLocalProvider(LocalMiuixBackdrop provides null) {
            Box {
                if (blurBackdrop != null) {
                    Box(Modifier.matchParentSize().miuixBarBlur(blurBackdrop, MiuixTheme.colorScheme.surface.copy(alpha = 0.8f)))
                }
                TopAppBar(
                    title = title,
                    expandable = false,
                    modifier = barModifier.then(
                        if (applyInsets) Modifier.background(barColor).scaffoldTopAppBarInsetsPadding()
                        else Modifier,
                    ),
                    color = barColor,
                    titleColor = titleColor.copy(alpha = titleColor.alpha * titleAlpha()),
                    subtitle = subtitle,
                    subtitleColor = subtitleColor,
                    navigationIcon = navigationIcon,
                    actions = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            content = actions,
                        )
                    },
                    scrollBehavior = nativeScrollBehavior,
                    defaultWindowInsetsPadding = !applyInsets && defaultWindowInsetsPadding,
                    titlePadding = titlePadding,
                    navigationIconPadding = navigationIconPadding,
                    actionIconPadding = actionIconPadding,
                    centerObstructionStart = centerObstructionStart,
                    bottomContent = bottomContent,
                )
            }
        }
    }
}

internal class MiuixTopBarBackdrop(val source: LayerBackdrop, val miuix: LayerBackdrop?)

@Composable
internal fun rememberMiuixTopBarBackdrop(): MiuixTopBarBackdrop? {
    val source = rememberMiuixBarBackdrop() ?: return null
    val glass = LocalUiAppearance.current.miuixTopBar != MiuixTopBarEffect.STANDARD
    return remember(source, glass) { MiuixTopBarBackdrop(source, source.takeIf { glass }) }
}

/** Native glass bars sample a sibling content layer, excluding their own controls. */
internal fun Modifier.miuixTopBarSource(backdrop: MiuixTopBarBackdrop?): Modifier =
    if (backdrop != null) layerBackdrop(backdrop.source) else this

@Composable
internal fun MiuixTopBarContainer(
    backdrop: MiuixTopBarBackdrop?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier.messageTopBar()) {
        val density = LocalDensity.current
        // Selection mode drops the subtitle; keep the measured row space without retaining
        // other controls (such as search tabs). Re-measure after width or font changes.
        val height = remember(maxWidth, density.density, density.fontScale) { TopBarHeight() }
        CompositionLocalProvider(
            LocalTopBarBackdrop provides backdrop?.miuix,
            LocalPageBarBackdrop provides backdrop?.source,
            LocalTopBarInsets provides true,
            LocalTopBarHeight provides height,
        ) {
            content()
        }
    }
}

@Composable
internal fun rememberMiuixBarBackdrop(): LayerBackdrop? =
    if (isRuntimeShaderSupported()) rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface) else null

@Composable
internal fun Modifier.miuixBarBlur(
    backdrop: LayerBackdrop,
    tint: Color,
    shape: Shape = RectangleShape,
): Modifier = textureBlur(
    backdrop = backdrop,
    shape = shape,
    blurRadius = 25f,
    colors = BlurDefaults.blurColors(blendColors = listOf(BlendColorEntry(color = tint))),
)
