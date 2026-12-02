package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@Composable
internal fun EditFieldSettingsMiuixList(
    state: LazyListState,
    paddingValues: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxHeight().scrollEndHaptic().pageOverscrollMiuix(scrollBehavior)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = scaffoldContentPadding(paddingValues, bottomExtra = 12.dp),
        overscrollEffect = null,
        content = content,
    )
}

@Composable
internal fun EditFieldListHintMiuix(hint: String, countText: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = hint,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = MiuixTheme.textStyles.footnote1.fontSize,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = countText,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = MiuixTheme.textStyles.footnote1.fontSize,
            maxLines = 1,
        )
    }
}

@Composable
internal fun EditFieldSettingsMiuixTopBar(
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onAdd: () -> Unit,
) {
    MiuixTopAppBar(
        title = stringResource(R.string.edit_field_settings_title),
        color = Color.Transparent,
        defaultWindowInsetsPadding = false,
        navigationIcon = {
            MiuixTopBarIconButton(onClick = onBack) {
                Icon(LucideIcons.ArrowLeft, stringResource(R.string.action_back))
            }
        },
        actions = {
            MiuixTopBarIconButton(onClick = onReset) {
                Icon(LucideIcons.RotateCcw, stringResource(R.string.reset_to_default))
            }
            MiuixTopBarIconButton(onClick = onAdd) {
                Icon(LucideIcons.Plus, contentDescription = stringResource(R.string.custom_tag_add_key))
            }
        },
        scrollBehavior = scrollBehavior,
    )
}
