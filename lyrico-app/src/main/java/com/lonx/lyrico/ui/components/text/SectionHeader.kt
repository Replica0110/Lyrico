package com.lonx.lyrico.ui.components.text

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** 区块标题：共享标题、副标题与右侧动作契约，字号与字色跟随当前主题。 */
@Composable
internal fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> SectionHeaderSalt(title, modifier, subtitle, action)
        UiEngine.MIUIX -> SectionHeaderMiuix(title, modifier, subtitle, action)
    }
}
