package com.lonx.lyrico.ui.components.progress

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator as MiuixCircularProgressIndicator

/** 圆形进度：Miuix 用自带指示器，Salt 回退到 Material3 并取 Salt 主题色。 */
@Composable
fun AppCircularProgressIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        CircularProgressIndicator(
            modifier = modifier.size(size),
            color = SaltTheme.colors.highlight,
            trackColor = SaltTheme.colors.stroke,
        )
    } else {
        MiuixCircularProgressIndicator(modifier = modifier)
    }
}
