package com.lonx.lyrico.ui.components.editor

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.inlineIconOnGlass
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt
import com.moriafly.salt.ui.Icon as SaltIcon

private const val COLLAPSED_TAG_INPUT_LINES = 10

internal val tagEditorViewportAnimationSpec = tween<Float>(
    durationMillis = 400,
    easing = FastOutSlowInEasing,
)

internal fun tagEditorViewportHeight(fullHeightPx: Int, collapsedHeightPx: Int, expansion: Float): Float {
    if (fullHeightPx <= 0) return 0f
    val full = fullHeightPx.toFloat()
    val collapsed = collapsedHeightPx.coerceIn(1, fullHeightPx).toFloat()
    return when {
        expansion <= 0f -> collapsed
        expansion >= 1f -> full
        else -> collapsed * (full / collapsed).pow(expansion)
    }
}

internal fun Constraints.tagEditorViewportConstraints(
    fullHeightPx: Int,
    collapsedHeightPx: Int,
    expansion: Float,
): Constraints {
    // 展开时沿用父布局约束。长 TTML 的自然高度可能超出 Constraints 能编码的有限高度。
    if (expansion >= 1f) return this
    val height = tagEditorViewportHeight(fullHeightPx, collapsedHeightPx, expansion).roundToInt()
    return Constraints.fitPrioritizingWidth(
        minWidth = minWidth,
        maxWidth = maxWidth,
        minHeight = minHeight,
        maxHeight = constrainHeight(height),
    )
}

internal object TagEditorFieldDefaults {
    @Composable
    fun compactTextStyle(): TextStyle = when (LocalUiEngine.current) {
        UiEngine.SALT -> SaltTheme.textStyles.main.copy(fontSize = 14.sp, lineHeight = 20.sp)
        UiEngine.MIUIX -> MiuixTheme.textStyles.body2
    }
}

/** Tag drafts share expansion and actions; each UI engine owns its field layout. */
@Composable
internal fun TagEditorField(
    label: String,
    state: TextFieldState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle? = null,
    grouped: Boolean = true,
    inputTransformation: InputTransformation? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    var focused by remember(state) { mutableStateOf(false) }
    var lineCount by remember(state) { mutableIntStateOf(0) }
    val canCollapse = lineCount > COLLAPSED_TAG_INPUT_LINES
    val toggleLabel = stringResource(if (expanded) R.string.action_collapse_field else R.string.action_expand_field)
    val expansionState = stringResource(if (expanded) R.string.field_expanded else R.string.field_collapsed)
    val headerModifier = if (canCollapse) {
        Modifier.clickable(role = Role.Button, onClickLabel = toggleLabel) { onExpandedChange(!expanded) }
            .semantics { stateDescription = expansionState }
    } else Modifier
    val inputModifier = Modifier.onFocusChanged { focused = it.isFocused }
        .semantics { contentDescription = label }
    val collapsed = canCollapse && !expanded
    val onLineCountChange: (Int) -> Unit = { count ->
        lineCount = count
    }
    val fieldActions: @Composable RowScope.() -> Unit = {
        actions()
        EditorIconAction(
            icon = LucideIcons.Close,
            label = stringResource(R.string.action_clear_field),
            enabled = state.text.isNotEmpty(),
            onClick = { state.setTextAndPlaceCursorAtEnd("") },
        )
    }
    when (LocalUiEngine.current) {
        UiEngine.SALT -> TagEditorFieldSalt(
            label = label,
            state = state,
            inputTransformation = inputTransformation,
            modifier = modifier,
            textStyle = textStyle,
            collapsed = collapsed,
            grouped = grouped,
            focused = focused,
            headerModifier = headerModifier,
            inputModifier = inputModifier,
            onLineCountChange = onLineCountChange,
            actions = fieldActions,
        )
        UiEngine.MIUIX -> TagEditorFieldMiuix(
            label = label,
            state = state,
            inputTransformation = inputTransformation,
            modifier = modifier,
            textStyle = textStyle,
            collapsed = collapsed,
            grouped = grouped,
            focused = focused,
            headerModifier = headerModifier,
            inputModifier = inputModifier,
            onLineCountChange = onLineCountChange,
            actions = fieldActions,
        )
    }
}

@Composable
internal fun EditorIconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = if (LocalUiEngine.current == UiEngine.SALT) {
        PillButtonDefaults.colors(
            containerColor = SaltTheme.colors.text.copy(alpha = 0.06f),
            disabledContainerColor = SaltTheme.colors.text.copy(alpha = 0.03f),
            contentColor = SaltTheme.colors.text,
        )
    } else {
        PillButtonDefaults.colors(
            containerColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f),
            disabledContainerColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.03f),
            contentColor = MiuixTheme.colorScheme.onSurface,
        ).inlineIconOnGlass()
    }
    PillButton(
        text = label,
        onClick = onClick,
        modifier = Modifier.size(24.dp).semantics { contentDescription = label },
        enabled = enabled,
        showText = false,
        style = PillButtonDefaults.style(PillButtonSize.Small).copy(
            height = 24.dp,
            iconOnlyPadding = PaddingValues(horizontal = 4.dp),
            shape = RoundedCornerShape(12.dp),
        ),
        colors = colors,
        leading = {
            val tint = colors.contentColor(selected = false, enabled = enabled)
            if (LocalUiEngine.current == UiEngine.SALT) {
                SaltIcon(rememberVectorPainter(icon), null, Modifier.size(16.dp), tint = tint)
            } else {
                Icon(icon, null, Modifier.size(16.dp), tint = tint)
            }
        },
    )
}

@Composable
internal fun EditorUndoAction(visible: Boolean, onUndo: () -> Unit, onCancelUndo: (() -> Unit)? = null) {
    if (onCancelUndo != null) {
        EditorIconAction(LucideIcons.Redo, stringResource(R.string.action_cancel_undo), onCancelUndo)
    } else if (visible) {
        EditorIconAction(LucideIcons.Undo, stringResource(R.string.action_undo_changes), onUndo)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TagEditorTextInput(
    state: TextFieldState,
    inputTransformation: InputTransformation?,
    modifier: Modifier,
    collapsed: Boolean,
    textStyle: TextStyle,
    cursorColor: Color,
    onLineCountChange: (Int) -> Unit,
) {
    var fullHeightPx by remember(state) { mutableIntStateOf(0) }
    var collapsedHeightPx by remember(state) { mutableIntStateOf(0) }
    // Animate the scroll viewport proportionally: long lyrics should not fill the
    // screen in the first frame just because their expanded height is very large.
    val viewportModifier = if (fullHeightPx > 0) {
        val expansion by animateFloatAsState(
            targetValue = if (collapsed) 0f else 1f,
            animationSpec = tagEditorViewportAnimationSpec,
            label = "TagEditorViewportExpansion",
        )
        Modifier.layout { measurable, constraints ->
            val viewport = constraints.tagEditorViewportConstraints(fullHeightPx, collapsedHeightPx, expansion)
            val placeable = measurable.measure(viewport)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
    } else Modifier
    CompositionLocalProvider(LocalBringIntoViewSpec provides TextFieldBringIntoViewSpec) {
        BasicTextField(
            state = state,
            inputTransformation = inputTransformation,
            modifier = modifier.fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                .then(viewportModifier),
            lineLimits = TextFieldLineLimits.MultiLine(),
            textStyle = textStyle,
            cursorBrush = SolidColor(cursorColor),
            onTextLayout = { getResult ->
                getResult()?.let { result ->
                    fullHeightPx = result.size.height
                    collapsedHeightPx = if (result.lineCount > COLLAPSED_TAG_INPUT_LINES) {
                        ceil(result.getLineBottom(COLLAPSED_TAG_INPUT_LINES - 1)).toInt()
                    } else result.size.height
                    onLineCountChange(result.lineCount)
                }
            },
        )
    }
}
