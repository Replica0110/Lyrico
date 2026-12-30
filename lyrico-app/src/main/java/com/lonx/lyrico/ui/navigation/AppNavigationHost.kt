package com.lonx.lyrico.ui.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.ui.NavDisplay
import kotlin.math.PI
import kotlinx.coroutines.CancellationException

// 以 miuix-nav 的响应周期和阻尼采样同一条曲线，前后页同步到达，避免位移不同导致弹簧先后停止。
// 入场守卫与页面转场共用同一规格和动画时钟，时长缩放（0.5/2 倍）下两者始终同步结束。
private const val ENTRY_DURATION_MS = 500

private val pageSlideEasing = run {
    val frequency = (2 * PI / 0.8).toFloat()
    val spring = FloatSpringSpec(dampingRatio = 0.95f, stiffness = frequency * frequency)
    Easing { fraction ->
        spring.getValueFromNanos((fraction * 1_000_000_000L).toLong(), 0f, 1f, 0f)
    }
}

private val pageSlide = tween<IntOffset>(durationMillis = ENTRY_DURATION_MS, easing = pageSlideEasing)

private val entrySpec = tween<Float>(durationMillis = ENTRY_DURATION_MS, easing = pageSlideEasing)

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
            val audio = viewModel { SearchAudio() }
            // 只保存已确认的业务退场页。恢复时在 Saver.restore 里、NavDisplay
            // 首次读取恢复栈之前完成出栈，避免退场页被重建后重复执行副作用；
            // 结果与返回栈一起回来。
            val guard = rememberSaveable(
                saver = Saver<EntryGuard, String>(
                    save = { it.departingId.orEmpty() },
                    restore = { saved ->
                        EntryGuard(saved.ifEmpty { null }).also { it.restore(stack) }
                    },
                ),
            ) { EntryGuard() }
            LaunchedEffect(guard.enteringId) {
                val enteringId = guard.enteringId ?: return@LaunchedEffect
                Animatable(0f).animateTo(1f, entrySpec)
                // 连续跳转时上一页的结束回调不能清掉新页的入场状态。
                if (guard.enteringId == enteringId) guard.finishEntry(stack)
            }
            LaunchedEffect(stack.lastOrNull()?.id) {
                if (stack.none { it.id == audio.pageId }) audio.song = null
            }
            NavDisplay(
                backStack = stack,
                modifier = Modifier.fillMaxSize(),
                onBack = {
                    stack.lastOrNull()?.let { guard.requestBack(stack, it.id) }
                },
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
                    val navigator = remember(page) { AppNavigator(stack, page, pendingResult, audio, guard) }
                    content(page.destination, navigator)
                }
            }
            // 入场窗口内接管预测手势：不 seek 转场，入场播完后提交才返回，取消无事。
            // 放在 NavDisplay 之后注册，优先级高于其内部的预测处理。
            PredictiveBackHandler(
                enabled = (guard.active || guard.gestureActive) && stack.size > 1,
            ) { progress ->
                val topId = stack.lastOrNull()?.id
                guard.gestureActive = true
                try {
                    progress.collect { }
                } catch (e: CancellationException) {
                    guard.gestureActive = false
                    throw e
                }
                guard.gestureActive = false
                if (topId != null) guard.requestBack(stack, topId)
            }
        }
    }
}
