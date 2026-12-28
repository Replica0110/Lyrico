package com.lonx.lyrico.ui.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AppNavigationHostMiuix(
    pages: NavBackStack,
    onBack: () -> Unit,
    content: @Composable (AppPage) -> Unit,
) {
    val radius = if (LocalActivity.current?.isInMultiWindowMode == true) 0.dp else rememberNavSystemCornerRadius()
    NavDisplay(
        backStack = pages,
        modifier = Modifier.fillMaxSize(),
        onBack = onBack,
        transition = NavTransitions.MiuixDefault,
        effects = NavDisplayEffects(
            cornerClipRadius = radius,
            backdropColor = MiuixTheme.colorScheme.surface,
        ),
    ) {
        entry<AppPage>(contentKey = { it.id }, content = content)
    }
}
