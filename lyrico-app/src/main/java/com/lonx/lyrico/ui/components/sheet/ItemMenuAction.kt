package com.lonx.lyrico.ui.components.sheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** Menu semantics are shared; each engine renders its own action row. */
@Composable
internal fun ItemMenuAction(
    title: String,
    icon: ImageVector? = null,
    tone: PreferenceIconTone = PreferenceIconTone.Tools,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ItemMenuActionSalt(title, icon, tone, summary, enabled, onClick)
        UiEngine.MIUIX -> ItemMenuActionMiuix(title, icon, tone, summary, enabled, onClick)
    }
}
