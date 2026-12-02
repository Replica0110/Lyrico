package com.lonx.lyrico.ui.components.progress

import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgressIndicator

/**
 * 线性进度：Miuix 用自带指示器；SaltUI 没有进度组件，
 * 回退到 Material3 指示器并取 Salt 主题色。
 */
@Composable
fun AppLinearProgressIndicator(progress: Float, modifier: Modifier = Modifier) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = modifier,
            color = SaltTheme.colors.highlight,
            trackColor = SaltTheme.colors.stroke,
        )
    } else {
        MiuixLinearProgressIndicator(progress = progress, modifier = modifier)
    }
}

/** 不确定进度。 */
@Composable
fun AppLinearProgressIndicator(modifier: Modifier = Modifier) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        LinearProgressIndicator(
            modifier = modifier,
            color = SaltTheme.colors.highlight,
            trackColor = SaltTheme.colors.stroke,
        )
    } else {
        MiuixLinearProgressIndicator(modifier = modifier)
    }
}
