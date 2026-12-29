package com.lonx.lyrico.ui.navigation

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import kotlin.math.PI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

// 以 miuix-nav 的响应周期和阻尼采样同一条曲线，前后页同步到达，避免位移不同导致弹簧先后停止。
// 视觉规格与原 NavDisplay 转场逐项一致：前进新页全宽滑入、旧页左移 1/4；
// 返回上一页从左移 1/4 处滑入、当前页全宽右滑出；普通转场 500ms 本曲线，
// 预测手势 250ms 线性跟手。只换实现（状态机宿主），不换样式。
private val pageSlideEasing = run {
    val frequency = (2 * PI / 0.8).toFloat()
    val spring = FloatSpringSpec(dampingRatio = 0.95f, stiffness = frequency * frequency)
    Easing { fraction ->
        spring.getValueFromNanos((fraction * 1_000_000_000L).toLong(), 0f, 1f, 0f)
    }
}

private val pageSlide = tween<Float>(durationMillis = 500, easing = pageSlideEasing)

/** 栈变更分类，决定宿主播放哪种转场。 */
internal enum class StackChange { None, Enter, Exit, Snap }

internal fun classifyStackChange(settledIds: List<String>, stackIds: List<String>): StackChange {
    if (settledIds == stackIds) return StackChange.None
    if (stackIds.isEmpty()) return StackChange.Snap
    // 截断回已有页面（普通 pop、单例复用）：旧顶页退出。
    if (stackIds.size < settledIds.size && settledIds.take(stackIds.size) == stackIds) {
        return StackChange.Exit
    }
    // 新顶页不在旧栈中（push、单例替换参数）：新页进入。
    if (stackIds.last() !in settledIds) return StackChange.Enter
    return StackChange.Snap
}

private enum class SceneKind { Idle, Enter, Exit, Predictive }

/**
 * 进入动画中途被手势返回打断时，退出进度从当前位移接续：
 * 进入进度 p 时上层页位移 1-p、下层页位移 -p/4，与退出进度 1-p 的
 * 几何（上层 1-p、下层 -(1-(1-p))/4=-p/4）完全一致，无跳变。
 * 手势进度在 [startProgress, 1] 区间内映射，松手完成到 1、取消回 startProgress。
 */
internal fun predictiveExitProgress(startProgress: Float, gestureProgress: Float): Float =
    startProgress + gestureProgress.coerceIn(0f, 1f) * (1f - startProgress)

/**
 * 一帧场景：固定组合顺序下层在前、上层在后，同一时刻最多两页。
 * 参考状态式导航的做法：退出动画播完才移除旧页，转场中不进新页，
 * 避免库保留退场场景时快速打断造成的层级/位移不同步。
 */
private class Scene(
    val below: AppPage?,
    val top: AppPage,
    val kind: SceneKind,
    val progress: Animatable<Float, *>,
)

/**
 * 静止场景仍组合下层页（栈顶第二页，停在 -1/4 视差位被顶页盖住）：
 * 返回时下层页从未销毁，滚动位置与 plain remember 都保留在点击前状态。
 */
internal fun idleBelowPage(stack: List<AppPage>, top: AppPage): AppPage? {
    val index = stack.indexOfFirst { it.id == top.id }
    return if (index > 0) stack[index - 1] else null
}

/** 每页独立的 ViewModelStore 与生命周期，按 page.id 存取，离场后清理。 */
private class PageHostState : ViewModelStoreOwner, LifecycleOwner {
    override val viewModelStore = ViewModelStore()
    override val lifecycle = LifecycleRegistry(this)

    fun destroy() {
        lifecycle.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}

private class PageStatesHolder : androidx.lifecycle.ViewModel() {
    val states = mutableMapOf<String, PageHostState>()
    override fun onCleared() {
        states.values.forEach { it.destroy() }
        states.clear()
    }
}

/** 下层/退场页的返回处理隔离：其内部 BackHandler 不得抢占宿主手势。 */
private class IsolatedBackOwner : OnBackPressedDispatcherOwner {
    override val lifecycle = LifecycleRegistry(this).apply {
        currentState = Lifecycle.State.STARTED
    }
    override val onBackPressedDispatcher = OnBackPressedDispatcher()
}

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
        val gate = remember { NavigationGate() }
        // A new external edit request replaces the host and must release all previous page stores.
        CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
            val audio = viewModel { SearchAudio() }
            LaunchedEffect(stack.lastOrNull()?.id) {
                if (stack.none { it.id == audio.pageId }) audio.song = null
            }
            NavigationSceneHost(stack, pendingResult, gate, audio, content)
        }
    }
}

@Composable
private fun NavigationSceneHost(
    stack: NavBackStack<AppPage>,
    pendingResult: androidx.compose.runtime.MutableState<EditorResult?>,
    gate: NavigationGate,
    audio: SearchAudio,
    content: @Composable (AppDestination, AppNavigator) -> Unit,
) {
    val saveableHolder = rememberSaveableStateHolder()
    // 页面 store 挂在宿主 ViewModel 上：配置变更保留，宿主真正销毁时统一清理。
    val pageStates = viewModel { PageStatesHolder() }.states
    val isolatedBack = remember { IsolatedBackOwner() }
    val realBack = LocalOnBackPressedDispatcherOwner.current

    var settledPages by remember { mutableStateOf(stack.toList()) }
    var scene by remember {
        mutableStateOf(Scene(idleBelowPage(stack, stack.last()), stack.last(), SceneKind.Idle, Animatable(1f)))
    }

    fun idleScene(top: AppPage = stack.last()) =
        Scene(idleBelowPage(stack, top), top, SceneKind.Idle, Animatable(1f))

    fun cleanupRemovedPages() {
        val alive = stack.mapTo(mutableSetOf()) { it.id }
        scene.below?.let { alive += it.id }
        alive += scene.top.id
        val removed = pageStates.keys.filter { it !in alive }
        removed.forEach { id ->
            pageStates.remove(id)?.destroy()
            saveableHolder.removeState(id)
        }
    }

    // 转场中收到的返回意图排队，动画落静止态后执行一层，不丢返回。
    var pendingBackCount by remember { mutableIntStateOf(0) }
    fun executePendingBack() {
        if (pendingBackCount > 0 && stack.size > 1) {
            pendingBackCount--
            gate.markTransition()
            stack.popPage()
        }
    }

    val stackIds = stack.map { it.id }
    LaunchedEffect(stackIds) {
        val settledIds = settledPages.map { it.id }
        when (classifyStackChange(settledIds, stackIds)) {
            StackChange.None -> {
                // 转场中途栈又变回原样（如进入中途被 pop 回）：直接落到静止态，不留半截场景。
                if (scene.kind != SceneKind.Idle) {
                    scene = idleScene()
                    gate.release()
                    cleanupRemovedPages()
                }
            }
            StackChange.Enter -> {
                val secondLast = stack.getOrNull(stack.lastIndex - 1)
                val departing = settledPages.lastOrNull()
                    ?.takeIf { it.id != stack.last().id && it.id !in stackIds }
                val entering = Scene(
                    below = departing ?: secondLast,
                    top = stack.last(),
                    kind = SceneKind.Enter,
                    progress = Animatable(0f),
                )
                scene = entering
                try {
                    entering.progress.animateTo(1f, pageSlide)
                    // 被手势返回打断时场景已切 Predictive，静止结算交给手势路径。
                    if (scene === entering) {
                        settledPages = stack.toList()
                        scene = idleScene()
                        gate.release()
                        cleanupRemovedPages()
                        executePendingBack()
                    }
                } catch (e: CancellationException) {
                    if (scene === entering) throw e
                }
            }
            StackChange.Exit -> {
                val departing = settledPages.last()
                val exiting = Scene(
                    below = stack.last(),
                    top = departing,
                    kind = SceneKind.Exit,
                    progress = Animatable(0f),
                )
                scene = exiting
                exiting.progress.animateTo(1f, pageSlide)
                if (scene === exiting) {
                    settledPages = stack.toList()
                    scene = idleScene()
                    gate.release()
                    cleanupRemovedPages()
                    executePendingBack()
                }
            }
            StackChange.Snap -> {
                settledPages = stack.toList()
                scene = idleScene()
                gate.release()
                cleanupRemovedPages()
            }
        }
    }

    // 预测手势：进度直接驱动与 slideBack 相同的几何；完成动画播完才真正 pop，
    // 取消则弹回。进入动画期间同样注册：进页面立刻手势返回可打断进入、
    // 从当前位移反向退出，取消则恢复进入动画，返回意图不丢。
    var gestureLocked by remember { mutableStateOf(false) }
    PredictiveBackHandler(
        enabled = stack.size > 1 && !gestureLocked && scene.kind != SceneKind.Exit,
    ) { flow ->
        val below = stack[stack.lastIndex - 1]
        val top = stack.last()
        val entering = scene.takeIf { it.kind == SceneKind.Enter }
        val startProgress = entering?.let { 1f - it.progress.value } ?: 0f
        val predictive = Scene(below, top, SceneKind.Predictive, Animatable(startProgress))
        scene = predictive
        // 停掉进入动画，其 animateTo 抛 CancellationException 后由进入分支
        // 识别场景已切换、不再做静止结算。
        entering?.progress?.stop()
        var sawProgress = false
        var committed = false
        try {
            flow.collect { event ->
                sawProgress = true
                predictive.progress.snapTo(
                    predictiveExitProgress(startProgress, event.progress),
                )
            }
            committed = true
            gestureLocked = true
            // 返回键无手势进度，走普通返回的 500ms 曲线（按剩余比例）；
            // 手势完成按剩余比例补完 250ms 线性。
            if (sawProgress) {
                val remaining = ((1f - predictive.progress.value) * 250).toInt().coerceAtLeast(0)
                predictive.progress.animateTo(1f, tween(remaining, easing = LinearEasing))
            } else {
                val remaining = ((1f - predictive.progress.value) * 500).toInt().coerceAtLeast(0)
                predictive.progress.animateTo(1f, tween(remaining, easing = pageSlideEasing))
            }
            // 退出播完才 pop；先同步 settled 与场景，pop 后效应看到无变更，不再播第二段。
            settledPages = stack.dropLast(1)
            scene = idleScene(below)
            gate.clearPending()
            gate.release()
            stack.popPage()
            cleanupRemovedPages()
            gestureLocked = false
            executePendingBack()
        } catch (e: CancellationException) {
            if (committed) {
                // 已提交的返回被二次手势打断补完动画：直接执行返回，不弹回卡住。
                settledPages = stack.dropLast(1)
                scene = idleScene(below)
                gate.clearPending()
                gate.release()
                stack.popPage()
                cleanupRemovedPages()
                gestureLocked = false
                executePendingBack()
            } else {
                withContext(NonCancellable) {
                    if (predictive.progress.value > startProgress) {
                        val back = ((predictive.progress.value - startProgress) * 250)
                            .toInt().coerceAtLeast(0)
                        predictive.progress.animateTo(
                            startProgress,
                            tween(back, easing = LinearEasing),
                        )
                    }
                    if (entering != null) {
                        // 取消打断进入的手势：从打断处恢复进入动画并正常结算。
                        val resumed = Scene(
                            below,
                            top,
                            SceneKind.Enter,
                            Animatable(1f - startProgress),
                        )
                        scene = resumed
                        val remaining = (startProgress * 500).toInt().coerceAtLeast(0)
                        resumed.progress.animateTo(
                            1f,
                            tween(remaining, easing = pageSlideEasing),
                        )
                        settledPages = stack.toList()
                        scene = idleScene(top)
                        gate.release()
                        cleanupRemovedPages()
                        executePendingBack()
                    } else {
                        scene = idleScene(top)
                    }
                }
            }
            throw e
        }
    }
    // 退出动画与手势补完期间的返回（硬件键/再次手势）排队，
    // 落静止态后执行一层，不吞返回、也不打断当前动画叠页。
    BackHandler(
        enabled = scene.kind == SceneKind.Exit ||
            (scene.kind == SceneKind.Predictive && gestureLocked),
    ) {
        gate.clearPending()
        pendingBackCount++
    }

    // 生命周期：静止顶页 RESUMED，其余已组合页 STARTED。
    SideEffect {
        scene.below?.let { page ->
            pageStates.getOrPut(page.id) { PageHostState() }
                .lifecycle.currentState = Lifecycle.State.STARTED
        }
        pageStates.getOrPut(scene.top.id) { PageHostState() }
            .lifecycle.currentState =
            if (scene.kind == SceneKind.Idle) Lifecycle.State.RESUMED else Lifecycle.State.STARTED
    }

    Box(Modifier.fillMaxSize()) {
        // 上下两页在同一 keyed 列表里组合：页面在下层/顶层槽位间移动时
        // 组合不销毁，滚动位置与 plain remember 保留。静止时下层页也常驻。
        // 不设全屏输入锁覆盖层：点按完整到达 clickable，涟漪与原版一致；
        // 转场中导航点击由门控排队、落静止态执行，不丢不叠页。
        val pages = listOfNotNull(scene.below, scene.top).distinctBy { it.id }
        pages.forEach { page ->
            key(page.id) {
                val isTop = page.id == scene.top.id
                PageScene(
                    page = page,
                    state = pageStates.getOrPut(page.id) { PageHostState() },
                    saveableHolder = saveableHolder,
                    backOwner = if (!isTop || scene.kind == SceneKind.Exit) isolatedBack else (realBack ?: isolatedBack),
                    // 静止时下层页被顶页盖住，挡住穿透点击；转场中露出的
                    // 下层页可点，涟漪正常、导航排队执行。
                    blockInput = !isTop && scene.kind == SceneKind.Idle,
                    offsetFraction = {
                        if (isTop) {
                            when (scene.kind) {
                                SceneKind.Enter -> 1f - scene.progress.value
                                SceneKind.Exit, SceneKind.Predictive -> scene.progress.value
                                SceneKind.Idle -> 0f
                            }
                        } else {
                            when (scene.kind) {
                                SceneKind.Enter -> -scene.progress.value / 4f
                                SceneKind.Exit, SceneKind.Predictive ->
                                    -(1f - scene.progress.value) / 4f
                                SceneKind.Idle -> -1f / 4f
                            }
                        }
                    },
                ) {
                    val navigator = remember(page) {
                        AppNavigator(stack, page, pendingResult, audio, gate)
                    }
                    content(page.destination, navigator)
                }
            }
        }
    }
}

@Composable
private fun PageScene(
    page: AppPage,
    state: PageHostState,
    saveableHolder: androidx.compose.runtime.saveable.SaveableStateHolder,
    backOwner: OnBackPressedDispatcherOwner,
    blockInput: Boolean = false,
    offsetFraction: () -> Float,
    content: @Composable () -> Unit,
) {
    // 恒定包装结构：顶层/下层走完全相同的组合树路径，只换
    // LocalOnBackPressedDispatcherOwner 的 value。条件分支会让页面
    // 角色切换时整棵子树 dispose 重建，滚动/涟漪/plain remember 全丢。
    CompositionLocalProvider(
        LocalOnBackPressedDispatcherOwner provides backOwner,
        LocalViewModelStoreOwner provides state,
        LocalLifecycleOwner provides state,
    ) {
        saveableHolder.SaveableStateProvider(page.id) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    translationX = size.width * offsetFraction()
                },
            ) {
                content()
                if (blockInput) {
                    Box(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                        .changes.forEach { it.consume() }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
