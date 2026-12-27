package com.lonx.lyrico

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.ui.NavDisplay
import com.lonx.lyrico.ui.navigation.AppDestination
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.navigation.AppPage
import com.lonx.lyrico.ui.navigation.AppScreen
import com.lonx.lyrico.ui.navigation.EditMetadataDestination
import com.lonx.lyrico.ui.navigation.EditorResult
import com.lonx.lyrico.ui.navigation.LibraryHomeDestination
import kotlin.math.PI

@Composable
fun LyricoApp(externalUri: Uri?, externalEditRequestId: Long = 0L) {
    val start = externalUri?.let { EditMetadataDestination(it.toString(), externalEditRequestId) }
        ?: LibraryHomeDestination
    AppNavigationHost(start) { destination, navigator -> AppScreen(destination, navigator) }
}

// 以 miuix-nav 的响应周期和阻尼采样同一条曲线，前后页同步到达，避免位移不同导致弹簧先后停止。
private val pageSlide = run {
    val frequency = (2 * PI / 0.8).toFloat()
    val spring = FloatSpringSpec(dampingRatio = 0.95f, stiffness = frequency * frequency)
    tween<IntOffset>(durationMillis = 500, easing = Easing { fraction ->
        spring.getValueFromNanos((fraction * 1_000_000_000L).toLong(), 0f, 1f, 0f)
    })
}

private val gestureSlide = tween<IntOffset>(durationMillis = 250, easing = LinearEasing)

private fun AnimatedContentTransitionScope<*>.slideBack(spec: FiniteAnimationSpec<IntOffset>) =
    slideIntoContainer(SlideDirection.End, spec) { it / 4 } togetherWith
        slideOutOfContainer(SlideDirection.End, spec)

@Composable
internal fun AppNavigationHost(
    start: AppDestination,
    content: @Composable (AppDestination, AppNavigator) -> Unit,
) {
    key(start) {
        val stack = rememberSerializable(serializer = NavBackStackSerializer(AppPage.serializer())) {
            NavBackStack(AppPage(start))
        }
        val pendingResult = rememberSaveable { mutableStateOf<EditorResult?>(null) }
        // A new external edit request replaces the host and must release all previous page stores.
        CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
            NavDisplay(
                backStack = stack,
                modifier = Modifier.fillMaxSize(),
                onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                transitionSpec = {
                    slideIntoContainer(SlideDirection.Start, pageSlide) togetherWith
                        slideOutOfContainer(SlideDirection.Start, pageSlide) { it / 4 }
                },
                popTransitionSpec = { slideBack(pageSlide) },
                predictivePopTransitionSpec = { slideBack(gestureSlide) },
            ) { page ->
                NavEntry(page, contentKey = page.id) {
                    val navigator = remember(page) { AppNavigator(stack, page, pendingResult) }
                    content(page.destination, navigator)
                }
            }
        }
    }
}
