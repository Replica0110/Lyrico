@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.outerPadding


@Composable
internal fun EditFieldSettingsSaltActions(onReset: () -> Unit, onAdd: () -> Unit) {
    SaltIconButton(
        icon = LucideIcons.RotateCcw,
        label = stringResource(R.string.reset_to_default),
        onClick = onReset,
    )
    SaltIconButton(
        icon = LucideIcons.Plus,
        label = stringResource(R.string.custom_tag_add_key),
        onClick = onAdd,
    )
}

@Composable
internal fun EditFieldSettingsSaltList(
    state: LazyListState,
    paddingValues: PaddingValues,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxHeight(),
        contentPadding = scaffoldContentPadding(paddingValues, bottomExtra = 12.dp),
        overscrollEffect = rememberOverscrollEffect(),
        content = content,
    )
}

@Composable
internal fun EditFieldListHintSalt(hint: String, countText: String) {
    Row(
        modifier = Modifier.fillMaxWidth().outerPadding(),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = hint,
            color = SaltTheme.colors.subText,
            style = SaltTheme.textStyles.sub,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = countText,
            color = SaltTheme.colors.subText,
            style = SaltTheme.textStyles.sub,
            maxLines = 1,
        )
    }
}
