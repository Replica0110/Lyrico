@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.lonx.lyrico.ui.screens.plugin

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.SourcePluginEntity
import com.lonx.lyrico.data.db.entity.capabilities
import com.lonx.lyrico.data.db.entity.displayName
import com.lonx.lyrico.data.db.entity.isEnabledFor
import com.lonx.lyrico.data.db.entity.sortOrderFor
import com.lonx.lyrico.data.plugin.PluginSourceType
import com.lonx.lyrico.data.plugin.supportsSourceType
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.plugin.distribution.PluginUpdateState
import com.lonx.lyrico.ui.components.ItemOrderState
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.PluginsIllustration
import com.lonx.lyrico.ui.components.plugin.PluginImportCandidateItem
import com.lonx.lyrico.ui.components.plugin.PluginImportFailedItem
import com.lonx.lyrico.ui.components.plugin.PluginImportMenu
import com.lonx.lyrico.ui.components.plugin.PluginImportResult
import com.lonx.lyrico.ui.components.plugin.PluginUpdateSheet
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.sheet.YesNoBottomSheet
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.PluginConfigDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
private fun PluginMessage.localizedText(): String = when (this) {
    is PluginMessage.UpdateResult -> if (error == null)
        stringResource(R.string.plugin_update_succeeded, name, version)
    else stringResource(R.string.plugin_update_failed, name, error)
    is PluginMessage.UpdateCheck -> when {
        failures > 0 -> stringResource(R.string.plugin_check_failed, failures)
        count > 0 -> stringResource(R.string.plugin_check_available, count)
        else -> stringResource(R.string.plugin_check_latest)
    }
    is PluginMessage.Failure -> stringResource(R.string.plugin_action_failed, reason)
    is PluginMessage.Status -> stringResource(when (this) {
        PluginMessage.Status.PACKAGE_SCANNED -> R.string.plugin_action_scanned
        PluginMessage.Status.INSTALLED -> R.string.plugin_action_imported
        PluginMessage.Status.DELETED -> R.string.plugin_action_deleted
        PluginMessage.Status.NAME_SAVED -> R.string.plugin_action_name_saved
        PluginMessage.Status.NO_PENDING_IMPORT -> R.string.plugin_action_no_pending
        PluginMessage.Status.NO_SELECTION -> R.string.plugin_action_no_selection
        PluginMessage.Status.BUSY -> R.string.plugin_action_busy
        PluginMessage.Status.WORKING -> R.string.plugin_action_working
        PluginMessage.Status.TIMED_OUT -> R.string.plugin_action_timeout
        PluginMessage.Status.CANNOT_OPEN_FILE -> R.string.plugin_action_cannot_open
        PluginMessage.Status.NO_INSTALLABLE_PLUGIN -> R.string.plugin_action_none_installable
        PluginMessage.Status.CATALOG_CHANGED -> R.string.plugin_catalog_changed
    })
}

private enum class PluginTypeTab(
    val sourceType: PluginSourceType,
    val setting: Setting,
) {
    METADATA(PluginSourceType.METADATA, Setting.MetadataSource),
    LYRICS(PluginSourceType.LYRICS, Setting.LyricsSource),
    COVER(PluginSourceType.COVER, Setting.CoverSource)
}

@Composable
@Destination<RootGraph>(route = "plugin_manager")
fun PluginManagerScreen(
    navigator: DestinationsNavigator,
    target: String? = null,
) {
    val viewModel: PluginViewModel = koinViewModel()
    val plugins by viewModel.plugins.collectAsState()
    val localeConfiguration = androidx.compose.ui.platform.LocalConfiguration.current
    LaunchedEffect(localeConfiguration) {
        com.lonx.lyrico.plugin.i18n.PluginLocales.update(localeConfiguration)
    }
    val uiState by viewModel.uiState.collectAsState()
    val updates by viewModel.online.updates.collectAsState()
    var showOnline by rememberSaveable(target) {
        mutableStateOf(target == Setting.Subscriptions.name || Setting.Subscriptions.child(target) != null)
    }
    var updateCandidate by remember { mutableStateOf<PluginUpdateState?>(null) }
    var showUpdateSheet by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.online.checkUpdates() }
    val pendingImport = uiState.pendingImport
    val context: Context = LocalContext.current
    var selectedTypeTab by rememberSaveable {
        mutableStateOf(PluginTypeTab.entries.firstOrNull { it.setting.name == target } ?: PluginTypeTab.METADATA)
    }
    var compactMode by rememberSaveable {
        mutableStateOf(
            context.getSharedPreferences(
                PLUGIN_MANAGER_PREFERENCES,
                Context.MODE_PRIVATE
            ).getBoolean(KEY_COMPACT_MODE, false)
        )
    }
    val savedPlugins = remember(plugins, selectedTypeTab) {
        plugins
            .filter {
                it.capabilities.supportsSourceType(selectedTypeTab.sourceType)
            }
            .sortedWith(
                compareBy<SourcePluginEntity> {
                    it.sortOrderFor(selectedTypeTab.sourceType)
                }.thenBy { it.displayName }
            )
    }
    val savedOrder = savedPlugins.map { it.id }
    val orderState = remember(selectedTypeTab) { ItemOrderState(savedOrder) }
    val pluginsById = savedPlugins.associateBy { it.id }
    val currentList = orderState.order.mapNotNull { pluginsById[it] }
    LaunchedEffect(savedOrder) { orderState.updateSaved(savedOrder) }
    // Long-lived pointer input callbacks must read the current state and category.
    val saveOrder by rememberUpdatedState {
        viewModel.setPluginOrder(
            orderState.order.mapNotNull { pluginsById[it] },
            selectedTypeTab.sourceType
        )
    }
    val lazyListState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val reorderableLazyColumnState = rememberReorderableLazyListState(lazyListState) { from, to ->
        if (orderState.move(from.key, to.key)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val topAppBarScrollBehavior = rememberPageScrollBehavior { lazyListState.canScrollBackward }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importPlugin(context, it) }
    }
    val operationMessage = uiState.message?.localizedText()
    LaunchedEffect(uiState.messageVersion) {
        operationMessage?.takeIf { it.isNotBlank() }?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
    var showUninstallDialog by rememberSaveable { mutableStateOf(false) }
    var pendingUninstallPluginId by rememberSaveable { mutableStateOf<String?>(null) }
    var showRenameDialog by rememberSaveable { mutableStateOf(false) }
    var pendingRenamePluginId by rememberSaveable { mutableStateOf<String?>(null) }
    val nameState = rememberTextFieldState()
    val customNameInput = nameState.text.toString()
    var showImportPreviewSheet by rememberSaveable { mutableStateOf(false) }
    var retainedImportState by remember { mutableStateOf(uiState) }

    LaunchedEffect(uiState) {
        if (pendingImport != null) retainedImportState = uiState
    }

    LaunchedEffect(pendingImport) {
        showImportPreviewSheet = pendingImport != null
    }

    val salt = LocalUiEngine.current == UiEngine.SALT
    val visuals = if (salt) pluginManagerVisualsSalt() else pluginManagerVisualsMiuix(topAppBarScrollBehavior)
    val toggleCompactMode: () -> Unit = {
        compactMode = !compactMode
        context.getSharedPreferences(
            PLUGIN_MANAGER_PREFERENCES,
            Context.MODE_PRIVATE
        ).edit().putBoolean(KEY_COMPACT_MODE, compactMode).apply()
    }

    PageScaffold(
        title = stringResource(id = R.string.plugin_manager_title),
        onBack = { navigator.navigateUp() },
        actions = {
            PluginManagerCompactActionSalt(compactMode, toggleCompactMode)
            PluginImportMenu(
                enabled = !uiState.isBusy,
                onLocal = { importLauncher.launch(arrayOf("*/*")) },
                onOnline = { showOnline = true },
                onCheckUpdates = viewModel::checkPluginUpdates
            )
        },
        miuixTopBar = {
            PluginManagerTopBarMiuix(compactMode, uiState.isBusy, toggleCompactMode,
                { navigator.navigateUp() }, { importLauncher.launch(arrayOf("*/*")) }, { showOnline = true },
                viewModel::checkPluginUpdates, topAppBarScrollBehavior)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(visuals.contentPadding(paddingValues))
        ) {
            val typeTabs = PluginTypeTab.entries.map { stringResource(it.setting.title) }
            val onTypeTabSelected: (Int) -> Unit = { index ->
                selectedTypeTab = PluginTypeTab.entries[index]
            }

            val tabContent: @Composable () -> Unit = {
            LazyColumn(
                state = lazyListState,
                modifier = visuals.listModifier
                    .fillMaxHeight(),
                contentPadding = PaddingValues(bottom = 12.dp),
                overscrollEffect = visuals.overscroll,
            ) {
                if (currentList.isEmpty()) {
                    item("empty") {
                        IllustratedEmptyState(
                            illustration = { PluginsIllustration(it) },
                            title = if (plugins.isEmpty()) {
                                stringResource(R.string.plugin_empty)
                            } else {
                                stringResource(
                                    R.string.plugin_type_empty,
                                    stringResource(selectedTypeTab.setting.title)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            icon = LucideIcons.FileDown,
                            actionText = stringResource(R.string.plugin_import_archive),
                            onAction = {
                                if (!uiState.isBusy) importLauncher.launch(arrayOf("*/*"))
                            },
                        )
                    }
                }

                itemsIndexed(
                    items = currentList,
                    key = { _, plugin -> plugin.id }
                ) { index, plugin ->
                    ReorderableItem(
                        state = reorderableLazyColumnState,
                        key = plugin.id
                    ) { _ ->
                        val interactionSource = remember { MutableInteractionSource() }

                        PluginListItem(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .padding(bottom = if (compactMode) 6.dp else 12.dp)
                                .clip(
                                    visuals.itemShape
                                )
                                .longPressDraggableHandle(
                                    onDragStarted = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragStopped = {
                                        saveOrder()
                                    },
                                    interactionSource = interactionSource
                                ),
                            plugin = plugin,
                            compact = compactMode,
                            enabled = plugin.isEnabledFor(selectedTypeTab.sourceType),
                            update = updates[plugin.id],
                            onUpdate = {
                                updateCandidate = updates[plugin.id]
                                showUpdateSheet = updateCandidate != null
                            },
                            onCancelUpdate = { viewModel.online.cancel(plugin.id) },
                            onUninstall = {
                                pendingUninstallPluginId = plugin.id
                                showUninstallDialog = true
                            },
                            onRename = {
                                pendingRenamePluginId = plugin.id
                                nameState.setTextAndPlaceCursorAtEnd(plugin.customName ?: plugin.name)
                                showRenameDialog = true
                            },
                            onCheckChanged = { enabled ->
                                viewModel.setEnabled(
                                    plugin.id,
                                    selectedTypeTab.sourceType,
                                    enabled
                                )
                            },
                            onConfig = {
                                navigator.navigate(PluginConfigDestination(plugin.id))
                            }
                        )
                    }
                }
            }
            }
            if (salt) PluginManagerTypeTabsSalt(typeTabs, selectedTypeTab.ordinal, onTypeTabSelected, tabContent)
            else PluginManagerTypeTabsMiuix(typeTabs, selectedTypeTab.ordinal, onTypeTabSelected, tabContent)
        }
    }

    val uninstallMessage = pendingUninstallPluginId?.let { id ->
        plugins.find { it.id == id }?.displayName?.let { name ->
            stringResource(R.string.plugin_uninstall_confirm_message, name)
        }
    }

    val dismissUninstall = { showUninstallDialog = false }
    val confirmUninstall = {
        pendingUninstallPluginId?.let { viewModel.uninstallPlugin(it) }
        showUninstallDialog = false
        pendingUninstallPluginId = null
    }
    if (salt) {
        PluginManagerUninstallDialogSalt(
            show = showUninstallDialog,
            message = uninstallMessage,
            onDismiss = { showUninstallDialog = false; pendingUninstallPluginId = null },
            onConfirm = confirmUninstall
        )
    } else {
        PluginManagerUninstallDialogMiuix(
            show = showUninstallDialog,
            message = uninstallMessage,
            onDismiss = dismissUninstall,
            onDismissFinished = { showUninstallDialog = false; pendingUninstallPluginId = null },
            onConfirm = confirmUninstall
        )
    }

    val pendingRenamePlugin = pendingRenamePluginId?.let { id ->
        plugins.find { it.id == id }
    }

    val renameHint = stringResource(R.string.plugin_custom_name_hint, pendingRenamePlugin?.name.orEmpty())
    if (salt) {
        PluginManagerRenameDialogSalt(showRenameDialog, nameState, renameHint,
            onDismiss = { showRenameDialog = false; pendingRenamePluginId = null },
            onConfirm = {
                pendingRenamePluginId?.let { viewModel.setCustomName(it, nameState.text.toString()) }
                showRenameDialog = false
                pendingRenamePluginId = null
            })
    } else {
        PluginManagerRenameDialogMiuix(showRenameDialog, nameState, renameHint,
            onDismiss = { showRenameDialog = false },
            onDismissFinished = { pendingRenamePluginId = null },
            onConfirm = {
                showRenameDialog = false
                pendingRenamePluginId?.let { viewModel.setCustomName(it, customNameInput) }
            })
    }

    PluginSubscriptionsSheet(showOnline, viewModel) { showOnline = false }
    PluginUpdateSheet(show = showUpdateSheet, candidate = updateCandidate,
        installed = plugins.firstOrNull { it.id == updateCandidate?.release?.id },
        error = updateCandidate?.error,
        onDismiss = { showUpdateSheet = false },
        onDismissFinished = { if (!showUpdateSheet) updateCandidate = null }, onConfirm = { selected ->
        viewModel.updatePlugin(selected)
        showUpdateSheet = false
    })

    YesNoBottomSheet(
        show = showImportPreviewSheet,
        scrollContent = true,
        allowDismiss = !uiState.isBusy,
        cancelEnabled = !uiState.isBusy,
        title = stringResource(R.string.plugin_import_found_title),
        onDismissRequest = {
            showImportPreviewSheet = false
        },
        enableNestedScroll = false,
        onDismissFinished = {
            if (!showImportPreviewSheet) {
                viewModel.dismissPendingImport()
                retainedImportState = uiState.copy(pendingImport = null)
            }
        },
        onCancel = {
            showImportPreviewSheet = false
        },
        confirmText = stringResource(when {
            uiState.importComplete -> R.string.plugin_import_done
            uiState.importResult?.failed?.isNotEmpty() == true -> R.string.plugin_online_retry
            else -> R.string.plugin_import_install
        }),
        confirmEnabled = !uiState.isBusy && (uiState.importComplete || uiState.selectedImportRoots.isNotEmpty()),
        onConfirm = {
            if (uiState.importComplete) showImportPreviewSheet = false else viewModel.installPendingImport()
        },
        content = {
            val previewState = if (pendingImport != null) uiState else retainedImportState
            previewState.pendingImport?.let { session ->
                PluginImportResult(previewState.importResult, previewState.importError)
                val completedIds = previewState.importResult?.installed.orEmpty().mapTo(mutableSetOf()) { it.id }
                val remaining = session.candidates.filter { it.manifest.id !in completedIds }
                Column(
                    modifier = Modifier
                        .fillMaxWidth(),
                ) {
                    if (remaining.isNotEmpty()) {
                        if (salt) PluginManagerImportSectionTitleSalt(stringResource(
                                R.string.plugin_import_installable_title,
                                remaining.size
                            ))
                        else PluginManagerImportSectionTitleMiuix(stringResource(
                                R.string.plugin_import_installable_title,
                                remaining.size
                            ), error = false)
                    }

                    remaining.forEach { candidate ->
                        val selected =
                            candidate.relativeRootInArchive in previewState.selectedImportRoots

                        PluginImportCandidateItem(
                            candidate = candidate,
                            selected = selected,
                            enabled = !previewState.isBusy,
                            onCheckedChange = { checked ->
                                viewModel.setImportCandidateSelected(
                                    candidate.relativeRootInArchive,
                                    checked
                                )
                            }
                        )
                        if (!salt) Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                if (previewState.importResult == null && session.failed.isNotEmpty()) {
                    if (salt) PluginManagerImportSectionTitleSalt(stringResource(
                            R.string.plugin_import_failed_title,
                            session.failed.size
                        ))
                        else PluginManagerImportSectionTitleMiuix(stringResource(
                            R.string.plugin_import_failed_title,
                            session.failed.size
                        ), error = true)

                    session.failed.forEach { failed ->
                        PluginImportFailedItem(failed = failed)
                        if (!salt) Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                if (salt) Spacer(modifier = Modifier.height(12.dp))
                else Spacer(modifier = Modifier.padding(vertical = 12.dp))
            }
        }
    )
}

private const val PLUGIN_MANAGER_PREFERENCES = "plugin_manager_preferences"
private const val KEY_COMPACT_MODE = "compact_mode"
