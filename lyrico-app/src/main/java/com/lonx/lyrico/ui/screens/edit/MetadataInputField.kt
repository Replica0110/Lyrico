package com.lonx.lyrico.ui.screens.edit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.audiotag.model.CustomTagField
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.editor.RatingStars
import com.lonx.lyrico.ui.components.editor.SaltEditorField
import com.lonx.lyrico.ui.components.editor.SaltEditorUndoAction
import com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoColors


internal const val LIMITED_LYRICS_INPUT_MAX_LINES = 30

@Composable
internal fun MetadataInputField(
    label: String,
    state: TextFieldState,
    modifier: Modifier = Modifier,
    isModified: Boolean = false,
    onRevert: () -> Unit,
    isMultiline: Boolean = false,
    limitMultilineLines: Boolean = false,
    actionButtons: @Composable RowScope.() -> Unit = {}
) {
    val fieldLabel = label + if (isModified) {
        "(" + stringResource(R.string.status_modified) + ")"
    } else {
        ""
    }
    if (LocalUiEngine.current == UiEngine.SALT) {
        MetadataInputFieldSalt(
            fieldLabel, state, modifier, isModified, onRevert,
            isMultiline, limitMultilineLines, actionButtons,
        )
    } else {
        MetadataInputFieldMiuix(
            fieldLabel, state, modifier, isModified, onRevert,
            isMultiline, limitMultilineLines, actionButtons,
        )
    }
}

@Composable
internal fun RatingField(rating: Int?, onRatingChange: (Int) -> Unit) {
    if (LocalUiEngine.current == UiEngine.SALT) RatingFieldSalt(rating, onRatingChange)
    else RatingFieldMiuix(rating, onRatingChange)
}

@Composable
internal fun CustomMetadataFieldEditor(
    field: CustomTagField,
    label: String,
    isModified: Boolean,
    onValueChange: (String) -> Unit,
    onRemove: () -> Unit,
    onRevert: () -> Unit
) {
    val fieldState = rememberEditorTextFieldState(value = field.value, onValueChange = onValueChange)
    if (LocalUiEngine.current == UiEngine.SALT) {
        CustomMetadataFieldEditorSalt(fieldState, label, isModified, onRemove, onRevert)
    } else {
        CustomMetadataFieldEditorMiuix(fieldState, label, isModified, onRemove, onRevert)
    }
}
