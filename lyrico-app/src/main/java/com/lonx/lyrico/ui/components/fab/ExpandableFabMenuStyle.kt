package com.lonx.lyrico.ui.components.fab

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme

data class ExpandableFabMenuStyle(
    val mainIcon: ImageVector = LucideIcons.Plus,
    val mainFabSize: Dp = 56.dp,
    val mainIconSize: Dp = 24.dp,
    val mainContainerColor: Color,
    val mainContentColor: Color,

    val expandedWidth: Dp = 228.dp,
    val minExpandedHeight: Dp = 56.dp,
    val maxExpandedHeight: Dp = 320.dp,
    val expandedContainerColor: Color,
    val collapsedCornerRadius: Dp = 28.dp,
    val cornerRadius: Dp = 22.dp,
    val contentPadding: PaddingValues = PaddingValues(4.dp),
    val scrimColor: Color = Color.Black.copy(alpha = 0.14f),
    val itemHeight: Dp = 45.dp,
    val itemIconSize: Dp = 20.dp,
    val itemContentColor: Color,
    val itemDisabledContentColor: Color,
) {
    companion object {
        /** 只有配色与主题不同，保持单个样式入口。 */
        @Composable
        fun default(): ExpandableFabMenuStyle =
            if (LocalUiEngine.current == UiEngine.SALT) {
                ExpandableFabMenuStyle(
                    mainContainerColor = SaltTheme.colors.highlight,
                    mainContentColor = SaltTheme.colors.onHighlight,
                    expandedContainerColor = SaltTheme.colors.popup.copy(alpha = 0.88f),
                    itemContentColor = SaltTheme.colors.text,
                    itemDisabledContentColor = SaltTheme.colors.subText.copy(alpha = 0.5f),
                )
            } else {
                ExpandableFabMenuStyle(
                    mainContainerColor = MiuixTheme.colorScheme.primary,
                    mainContentColor = MiuixTheme.colorScheme.onPrimary,
                    expandedContainerColor = MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.84f),
                    itemContentColor = MiuixTheme.colorScheme.onSurface,
                    itemDisabledContentColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
            }
    }
}

object FabIconColors {
    private val isDark: Boolean
        @Composable
        get() = if (LocalUiEngine.current == UiEngine.SALT) {
            SaltTheme.colors.background.luminance() < 0.5f
        } else {
            MiuixTheme.colorScheme.background.luminance() < 0.5f
        }

    val blue: Color
        @Composable get() = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

    val indigo: Color
        @Composable get() = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)

    val violet: Color
        @Composable get() = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)

    val emerald: Color
        @Composable get() = if (isDark) Color(0xFF34D399) else Color(0xFF059669)

    val teal: Color
        @Composable get() = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)

    val cyan: Color
        @Composable get() = if (isDark) Color(0xFF22D3EE) else Color(0xFF0891B2)

    val amber: Color
        @Composable get() = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)

    val rose: Color
        @Composable get() = if (isDark) Color(0xFFF472B6) else Color(0xFFDB2777)

    val red: Color
        @Composable get() = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
}
