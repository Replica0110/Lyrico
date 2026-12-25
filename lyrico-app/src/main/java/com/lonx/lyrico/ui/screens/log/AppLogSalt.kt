@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.log

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.AppLogEntity
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.SaltDropdownRow
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.LogsIllustration
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.TargetRow
import com.lonx.lyrico.ui.screens.settings.rememberListFocus
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.screen.ScreenCard

@Composable
internal fun AppLogPageSalt(
    target: String?,
    logs: List<AppLogEntity>,
    levelLabels: List<String>,
    typeLabels: List<String>,
    selectedLevelIndex: Int,
    selectedTypeIndex: Int,
    logRetentionItems: List<String>,
    selectedLogRetentionIndex: Int,
    selectedLog: AppLogEntity?,
    showDetailSheet: Boolean,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onLevelSelected: (Int) -> Unit,
    onTypeSelected: (Int) -> Unit,
    onRetentionSelected: (Int) -> Unit,
    onLogClick: (AppLogEntity) -> Unit,
    onDismissDetail: () -> Unit,
    onDismissDetailFinished: () -> Unit,
    onCopyLog: (AppLogEntity) -> Unit,
) {
    val topBarListState = rememberLazyListState()
    val focus = rememberListFocus(topBarListState, Setting.Logs.child(target), 0)
    PageScaffold(
        title = stringResource(R.string.app_log_title),
        onBack = onBack,
        actions = {
            SaltIconButton(
                icon = LucideIcons.Share2,
                label = stringResource(R.string.action_export_logs),
                enabled = logs.isNotEmpty(),
                onClick = onExport
            )
            SaltIconButton(
                icon = LucideIcons.Trash,
                label = stringResource(R.string.action_delete),
                enabled = logs.isNotEmpty(),
                tint = SaltTheme.colors.error,
                onClick = onDelete
            )
        },
        // SaltUI 3.0.0-beta02 没有 Snackbar，Salt 侧改用平台 Toast（与项目其它 Salt 路径一致）。
    ) { paddingValues ->
        LazyColumn(
            state = topBarListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = scaffoldContentPadding(
                paddingValues = paddingValues,
                topExtra = 8.dp,
                bottomExtra = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item("filters") {
                Box(focus?.sectionModifier ?: Modifier) {
                    ScreenCard {
                        focus.TargetRow(Setting.LogLevel) {
                            SaltDropdownRow(
                                title = stringResource(Setting.LogLevel.title),
                                icon = Setting.LogLevel.icon(), tone = Setting.LogLevel.tone,
                                labels = levelLabels,
                                selectedIndex = selectedLevelIndex,
                            ) { index ->
                                onLevelSelected(index)
                            }
                        }
                        focus.TargetRow(Setting.LogType) {
                            SaltDropdownRow(
                                title = stringResource(Setting.LogType.title),
                                icon = Setting.LogType.icon(), tone = Setting.LogType.tone,
                                labels = typeLabels,
                                selectedIndex = selectedTypeIndex,
                            ) { index ->
                                onTypeSelected(index)
                            }
                        }
                        focus.TargetRow(Setting.LogRetention) {
                            SaltDropdownRow(
                                title = stringResource(Setting.LogRetention.title),
                                icon = Setting.LogRetention.icon(), tone = Setting.LogRetention.tone,
                                labels = logRetentionItems,
                                selectedIndex = selectedLogRetentionIndex,
                            ) { index ->
                                onRetentionSelected(index)
                            }
                        }
                    }
                }
            }

            if (logs.isEmpty()) {
                item("empty") {
                    IllustratedEmptyState(
                        illustration = { LogsIllustration(it) },
                        title = stringResource(R.string.app_log_empty),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    AppLogItem(log = log, onClick = { onLogClick(log) })
                }
            }
        }
    }

    AppLogDetailSheet(
        show = showDetailSheet,
        log = selectedLog,
        onDismiss = onDismissDetail,
        onDismissFinished = onDismissDetailFinished,
        onCopy = onCopyLog,
    )
}

@Composable
private fun AppLogItem(
    log: AppLogEntity,
    onClick: () -> Unit
) {
    Card(modifier = Modifier.padding(horizontal = 12.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SeverityBadge(log.level)
                    Text(
                        text = stringResource(log.type.labelRes),
                        style = SaltTheme.textStyles.main,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                    )
                }
                Text(
                    text = formatTime(log.createdAt),
                    style = SaltTheme.textStyles.sub,
                    color = SaltTheme.colors.subText,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = log.message,
                style = SaltTheme.textStyles.main,
                color = SaltTheme.colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = log.tag,
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            log.displayRelatedId?.takeIf { it.isNotBlank() }?.let {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = it,
                    style = SaltTheme.textStyles.sub,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SeverityBadge(level: AppLogLevel) {
    val background = when (level) {
        AppLogLevel.ERROR -> SaltTheme.colors.error
        AppLogLevel.WARNING -> SaltTheme.colors.warning
        AppLogLevel.INFO -> SaltTheme.colors.highlight
        AppLogLevel.DEBUG -> SaltTheme.colors.subBackground
    }
    val content = when (level) {
        AppLogLevel.ERROR, AppLogLevel.INFO -> SaltTheme.colors.onHighlight
        AppLogLevel.WARNING, AppLogLevel.DEBUG -> SaltTheme.colors.text
    }
    Text(
        text = stringResource(level.labelRes),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        color = content,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1
    )
}

@Composable
private fun AppLogDetailSheet(
    show: Boolean,
    log: AppLogEntity?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onCopy: (AppLogEntity) -> Unit
) {
    SaltBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        groupContent = true,
        // 详情是纯文本，没有自带滚动，由弹层滚动。
        scrollContent = true,
        title = stringResource(R.string.app_log_detail_title),
        header = log?.let { current ->
            {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SaltIconButton(
                        icon = LucideIcons.Copy,
                        label = stringResource(R.string.action_copy_log),
                        onClick = { onCopy(current) },
                    )
                }
            }
        },
    ) {
        val current = log ?: return@SaltBottomSheet
        AppLogDetailContent(current)
    }
}

@Composable
private fun AppLogDetailContent(log: AppLogEntity) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        DetailRow(
            stringResource(R.string.app_log_field_time),
            formatDateTime(log.createdAt)
        )
        DetailRow(
            stringResource(R.string.app_log_field_level),
            stringResource(log.level.labelRes)
        )
        DetailRow(
            stringResource(R.string.app_log_field_type),
            stringResource(log.type.labelRes)
        )
        DetailRow(stringResource(R.string.app_log_field_tag), log.tag)
        log.displayRelatedId?.let {
            DetailRow(stringResource(R.string.app_log_field_related), it)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.app_log_field_message),
            color = SaltTheme.colors.subText,
            style = SaltTheme.textStyles.sub,
            fontWeight = FontWeight.Bold
        )
        SelectionContainer {
            Text(
                text = log.message,
                modifier = Modifier.padding(top = 4.dp),
                color = SaltTheme.colors.text
            )
        }
        log.detail?.takeIf { it.isNotBlank() }?.let { detail ->
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.app_log_field_detail),
                color = SaltTheme.colors.subText,
                style = SaltTheme.textStyles.sub,
                fontWeight = FontWeight.Bold
            )
            SelectionContainer {
                Text(
                    text = detail,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    color = SaltTheme.colors.text,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Text(
            text = label,
            color = SaltTheme.colors.subText,
            style = SaltTheme.textStyles.sub,
            fontWeight = FontWeight.Bold
        )
        SelectionContainer {
            Text(
                text = value,
                color = SaltTheme.colors.text,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun rememberAppLogMessageSalt(): suspend (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show() }
    }
}
