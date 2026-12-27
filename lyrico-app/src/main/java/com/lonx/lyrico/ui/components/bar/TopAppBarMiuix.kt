package com.lonx.lyrico.ui.components.bar

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.message.messageTopBar
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopAppBarInsetsPadding
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalTopBarBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
internal val LocalTopBarInsets = staticCompositionLocalOf { false }
internal val LocalGlassTopBar = staticCompositionLocalOf { false }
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
    navigationIconPadding: Dp = GlassTopAppBarDefaults.HorizontalPadding,
    actionIconPadding: Dp = GlassTopAppBarDefaults.HorizontalPadding,
    centerObstructionStart: Dp = Dp.Unspecified,
    titleAlpha: () -> Float = { 1f },
    retainHeight: Boolean = true,
    bottomContent: @Composable () -> Unit = {},
) {
    val nativeScrollBehavior = scrollBehavior?.nativeBehavior
    val backdrop = LocalTopBarBackdrop.current
    val effect = LocalUiAppearance.current.miuixTopBar
    val applyInsets = LocalTopBarInsets.current
    val height = LocalTopBarHeight.current
    val density = LocalDensity.current
    val barModifier = if (!retainHeight || height == null) modifier else modifier
        .heightIn(min = height.minimum)
        .onSizeChanged { height.include(with(density) { it.height.toDp() }) }
    CompositionLocalProvider(LocalTopBarButtonSize provides GlassTopAppBarDefaults.ButtonSize) {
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
            TopAppBar(
                title = title,
                expandable = false,
                modifier = barModifier.then(
                    if (applyInsets) Modifier.background(MiuixTheme.colorScheme.surface).scaffoldTopAppBarInsetsPadding()
                    else Modifier,
                ),
                color = if (applyInsets) MiuixTheme.colorScheme.surface else color,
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

internal class MiuixTopBarBackdrop(val miuix: LayerBackdrop)

@Composable
internal fun rememberMiuixTopBarBackdrop(
    enabled: Boolean = rememberMiuixTopBarEnabled(),
): MiuixTopBarBackdrop? {
    if (!enabled || Build.VERSION.SDK_INT < 33) return null
    val source = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    return remember(source) { MiuixTopBarBackdrop(source) }
}

/** Native glass bars sample a sibling content layer, excluding their own controls. */
internal fun Modifier.miuixTopBarSource(backdrop: MiuixTopBarBackdrop?): Modifier =
    if (backdrop != null) layerBackdrop(backdrop.miuix) else this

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
            LocalTopBarInsets provides true,
            LocalTopBarHeight provides height,
        ) {
            content()
        }
    }
}

@Composable
internal fun rememberMiuixTopBarEnabled(): Boolean =
    LocalUiAppearance.current.miuixTopBar != MiuixTopBarEffect.STANDARD
