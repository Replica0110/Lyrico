package com.lonx.lyrico.ui.components.effect

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BackdropEffectScope
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

internal val LocalMiuixBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Window-based dialogs and sheets need menus in a window above their owner. */
internal val LocalMiuixMenuWindowHost = staticCompositionLocalOf { false }

/** Records page content only; the Scaffold popup host must remain outside this container. */
@Composable
internal fun MiuixBackdropContent(content: @Composable () -> Unit) {
    val backdrop = LocalMiuixBackdrop.current
    val menus = remember { mutableStateListOf<@Composable BoxScope.() -> Unit>() }
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalGlassMenus provides menus) {
            Box(Modifier.fillMaxSize().then(if (backdrop is LayerBackdrop) Modifier.layerBackdrop(backdrop) else Modifier)) {
                content()
            }
        }
        menus.forEach { menu -> key(menu) { menu() } }
    }
}

internal val LocalGlassMenus = staticCompositionLocalOf<MutableList<@Composable BoxScope.() -> Unit>?> {
    null
}

@Composable
internal fun rememberMiuixPanelBackdrop(parent: Backdrop): MiuixPanelBackdrop {
    val panel = rememberLayerBackdrop()
    return remember(parent, panel) { MiuixPanelBackdrop(parent, panel) }
}

/** 内层菜单可以超出面板，采样边界沿用父层，面板只覆盖自己所在的区域。 */
internal class MiuixPanelBackdrop(
    private val parent: Backdrop,
    private val panel: LayerBackdrop,
) : Backdrop by parent {
    private var scrim by mutableStateOf<State<Color>?>(null)

    @Composable
    fun capture(scrimColor: State<Color>): Modifier {
        DisposableEffect(this, scrimColor) {
            scrim = scrimColor
            onDispose { scrim = null }
        }
        return Modifier.layerBackdrop(panel)
    }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float,
    ) {
        with(parent) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
        val color = scrim?.value ?: Color.Transparent
        if (color.alpha > 0f) {
            // 遮罩随弹层动画变化，也要覆盖模糊在菜单边缘之外采样的区域。
            val padding = (density as? BackdropEffectScope)?.padding ?: 0f
            inset(-padding / downscaleFactor) { drawRect(color, blendMode = BlendMode.SrcAtop) }
        }
        with(panel) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
    }
}
