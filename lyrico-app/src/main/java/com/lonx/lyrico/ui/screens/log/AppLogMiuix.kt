package com.lonx.lyrico.ui.screens.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.AppLogEntity
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.LogsIllustration
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.sheet.MiuixBottomSheet
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.TargetRow
import com.lonx.lyrico.ui.screens.settings.rememberListFocus
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun AppLogPageMiuix(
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
    snackbarHostState: SnackbarHostState,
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
    val topAppBarScrollBehavior = rememberPageScrollBehavior { topBarListState.canScrollBackward }
    PageScaffold(
        title = stringResource(R.string.app_log_title),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        miuixTopBar = {
            MiuixTopAppBar(
                color = Color.Transparent,
                defaultWindowInsetsPadding = false,
                title = stringResource(R.string.app_log_title),
                navigationIcon = {
                    MiuixTopBarIconButton(onClick = onBack) {
                        Icon(
                            imageVector = LucideIcons.ArrowLeft,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    MiuixTopBarIconButton(
                        enabled = logs.isNotEmpty(),
                        onClick = onExport
                    ) {
                        Icon(
                            imageVector = LucideIcons.Share2,
                            contentDescription = stringResource(R.string.action_export_logs)
                        )
                    }
                    MiuixTopBarIconButton(
                        enabled = logs.isNotEmpty(),
                        onClick = onDelete
                    ) {
                        Icon(
                            imageVector = LucideIcons.Trash,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MiuixTheme.colorScheme.error
                        )
                    }
                },
                scrollBehavior = topAppBarScrollBehavior
            )
        }
    ) { paddingValues ->
        LazyColumn(
            state = topBarListState,
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .pageOverscrollMiuix(topAppBarScrollBehavior)
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
            contentPadding = scaffoldContentPadding(
                paddingValues = paddingValues,
                topExtra = 8.dp,
                bottomExtra = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item("filters") {
                Box(focus?.sectionModifier ?: Modifier) {
                    Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                        focus.TargetRow(Setting.LogLevel) {
                            MiuixDropdownPreference(
                                startAction = { PreferenceIcon(Setting.LogLevel.icon(), Setting.LogLevel.tone) },
                                title = stringResource(Setting.LogLevel.title),
                                items = levelLabels,
                                selectedIndex = selectedLevelIndex,
                                onSelectedIndexChange = onLevelSelected
                            )
                        }
                        focus.TargetRow(Setting.LogType) {
                            MiuixDropdownPreference(
                                startAction = { PreferenceIcon(Setting.LogType.icon(), Setting.LogType.tone) },
                                title = stringResource(Setting.LogType.title),
                                items = typeLabels,
                                selectedIndex = selectedTypeIndex,
                                onSelectedIndexChange = onTypeSelected
                            )
                        }
                        focus.TargetRow(Setting.LogRetention) {
                            MiuixDropdownPreference(
                                startAction = { PreferenceIcon(Setting.LogRetention.icon(), Setting.LogRetention.tone) },
                                title = stringResource(Setting.LogRetention.title),
                                summary = stringResource(R.string.log_retention_summary),
                                items = logRetentionItems,
                                selectedIndex = selectedLogRetentionIndex,
                                onSelectedIndexChange = onRetentionSelected
                            )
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
    Card(
        modifier = Modifier.padding(horizontal = 12.dp)
    ) {
        BasicComponent(
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            onClick = onClick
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
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
                Text(
                    style = MiuixTheme.textStyles.body2,
                    text = formatTime(log.createdAt),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = log.message,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = log.tag,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            log.displayRelatedId?.takeIf { it.isNotBlank() }?.let {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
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
        AppLogLevel.ERROR -> MiuixTheme.colorScheme.error
        AppLogLevel.WARNING -> MiuixTheme.colorScheme.tertiaryContainer
        AppLogLevel.INFO -> MiuixTheme.colorScheme.primary
        AppLogLevel.DEBUG -> MiuixTheme.colorScheme.secondaryContainer
    }
    val content = when (level) {
        AppLogLevel.ERROR -> MiuixTheme.colorScheme.onError
        AppLogLevel.WARNING -> MiuixTheme.colorScheme.onSurface
        AppLogLevel.INFO -> MiuixTheme.colorScheme.onPrimary
        AppLogLevel.DEBUG -> MiuixTheme.colorScheme.onSurfaceVariantActions
    }
    Text(
        text = stringResource(level.labelRes),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        color = content,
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
    MiuixBottomSheet(
        show = show,
        enableNestedScroll = false,
        title = stringResource(R.string.app_log_detail_title),
        tools = log?.let { current ->
            {
                MiuixTopBarIconButton(onClick = { onCopy(current) }) {
                    Icon(
                        imageVector = LucideIcons.Copy,
                        contentDescription = stringResource(R.string.action_copy_log)
                    )
                }
            }
        },
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished
    ) {
        val current = log ?: return@MiuixBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            AppLogDetailContent(current)
        }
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
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontWeight = FontWeight.Bold
        )
        SelectionContainer {
            Text(
                text = log.message,
                modifier = Modifier.padding(top = 4.dp),
                color = MiuixTheme.colorScheme.onSurface
            )
        }
        log.detail?.takeIf { it.isNotBlank() }?.let { detail ->
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.app_log_field_detail),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontWeight = FontWeight.Bold
            )
            SelectionContainer {
                Text(
                    text = detail,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    color = MiuixTheme.colorScheme.onSurface,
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
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontWeight = FontWeight.Bold
        )
        SelectionContainer {
            Text(
                text = value,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun rememberAppLogMessageMiuix(snackbarHostState: SnackbarHostState): suspend (String) -> Unit =
    remember(snackbarHostState) {
        { text -> snackbarHostState.showSnackbar(text) }
    }
