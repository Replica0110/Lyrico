package com.lonx.lyrico.ui.components.sheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import top.yukonga.miuix.kmp.basic.BasicComponentColors
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ItemMenuActionMiuix(
    title: String,
    icon: ImageVector?,
    tone: PreferenceIconTone = PreferenceIconTone.Tools,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = title,
        summary = summary,
        enabled = enabled,
        startAction = if (icon == null) null else { { PreferenceIcon(icon, tone, enabled = enabled) } },
        titleColor = BasicComponentColors(
            if (tone == PreferenceIconTone.Danger) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurface,
            MiuixTheme.colorScheme.disabledOnSecondaryVariant,
        ),
        onClick = onClick,
    )
}
