@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.data.editfield.toEditFieldBlocks
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.editor.CustomTagInputDialog
import com.lonx.lyrico.ui.components.fab.ExpandableFabMenu
import com.lonx.lyrico.ui.components.fab.ExpandableFabMenuStyle
import com.lonx.lyrico.ui.components.fab.FabIconColors
import com.lonx.lyrico.ui.components.fab.FabMenuItem
import com.lonx.lyrico.ui.components.fab.GlassFabBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.EditFieldSettingsDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel


internal enum class BatchEditTab(val labelRes: Int) {
    Config(R.string.batch_edit_tab_config),
    Preview(R.string.batch_edit_tab_preview)
}

internal sealed interface BatchEditValueTarget {
    data class Field(val field: BatchEditField) : BatchEditValueTarget
    data class CustomTag(val key: String) : BatchEditValueTarget
}

@Stable
internal class BatchEditSelectionOptions<T>(
    private val scope: CoroutineScope,
    private val onFailure: () -> Unit
) {
    var items by mutableStateOf<List<T>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var visible by mutableStateOf(false)
        private set
    private var request: Job? = null

    fun open(load: suspend () -> List<T>) {
        items = emptyList()
        visible = true
        loadWhileVisible(load) { items = it }
    }

    fun <R> loadWhileVisible(load: suspend () -> R, onLoaded: (R) -> Unit) {
        request?.cancel()
        loading = true
        request = scope.launch {
            try {
                val loaded = load()
                if (isActive && visible) onLoaded(loaded)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BatchEdit", "Failed to load selection", e)
                if (isActive && visible) onFailure()
            } finally {
                if (isActive) loading = false
            }
        }
    }

    fun dismiss() {
        request?.cancel()
        loading = false
        visible = false
    }
}

@Composable
@Destination<RootGraph>(route = "batch_edit")
fun BatchEditScreen(navigator: DestinationsNavigator) {
    val viewModel: BatchEditViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val visibleFields by viewModel.visibleFields.collectAsStateWithLifecycle()
    val collapsedFields by viewModel.collapsedFields.collectAsStateWithLifecycle()
    val visibleFieldCodes = remember(visibleFields) { visibleFields.map { it.code }.toSet() }
    val fieldBlocks = remember(visibleFields) { visibleFields.toEditFieldBlocks() }
    var showCoverMenu by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showAddCustomTagDialog by remember { mutableStateOf(false) }
    var expandedFabMenu by remember { mutableStateOf(false) }
    var valueTarget by remember { mutableStateOf<BatchEditValueTarget?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val onLoadFailed: () -> Unit = remember(context, messages) {
        { messages.show(context.getString(R.string.load_failed), MessageKind.Error) }
    }
    val valuePicker = remember(scope, onLoadFailed) {
        BatchEditSelectionOptions<BatchEditSelectableValue>(scope, onLoadFailed)
    }
    val coverPicker = remember(scope, onLoadFailed) {
        BatchEditSelectionOptions<BatchEditSelectableCover>(scope, onLoadFailed)
    }
    val tabs = remember { BatchEditTab.entries }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val currentTab = tabs[pagerState.currentPage]
    val customTagNames = remember(visibleFields) {
        visibleFields.filter { it.custom }.associate {
            requireNotNull(EditFieldRegistry.customTagKeyOf(it.code)) to it.customTagTitle
        }
    }
    val edits = remember(uiState, visibleFields) { BatchEditChanges(uiState, visibleFieldCodes, customTagNames) }
    // 保存进度不影响编辑内容，避免进度更新使展开的预览重新读取已写入的歌词。
    val editPreviews = remember(
        edits.toTaskConfig(), visibleFields, uiState.selectedSongsVersion, uiState.customTagPreviewVersion
    ) { viewModel.buildEditPreviews(edits) }
    val visibleCustomKeys = remember(customTagNames) { customTagNames.keys.toList() }
    LaunchedEffect(visibleCustomKeys) {
        viewModel.loadCustomTagPreviewValues(visibleCustomKeys)
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { viewModel.updateCover(it) } }

    fun openValuePicker(target: BatchEditValueTarget, load: suspend () -> List<BatchEditSelectableValue>) {
        valueTarget = target
        valuePicker.open(load)
    }

    fun applyCoverSource(cover: Any) {
        when (cover) {
            is String -> viewModel.updateCover(cover.toUri())
            is ByteArray -> {
                val tempFile = java.io.File.createTempFile("cover", ".jpg")
                tempFile.writeBytes(cover)
                viewModel.updateCover(android.net.Uri.fromFile(tempFile))
            }
        }
    }

    val salt = LocalUiEngine.current == UiEngine.SALT
    val topAppBarScrollBehavior = rememberPageScrollBehavior()
    val tabLabels = tabs.map { tab ->
        if (tab == BatchEditTab.Preview) stringResource(tab.labelRes, editPreviews.size)
        else stringResource(tab.labelRes)
    }

    BackHandler(enabled = !uiState.isSaving) {
        if (expandedFabMenu) expandedFabMenu = false else navigator.popBackStack()
    }
    GlassFabBackdrop(
        background = {
            PageScaffold(
                title = stringResource(R.string.batch_edit_title),
                onBack = { if (!uiState.isSaving) navigator.popBackStack() },
                actions = {
                    if (salt) BatchEditSaltAction(!uiState.isSaving, viewModel::saveBatchEdit)
                    else BatchEditMiuixAction(!uiState.isSaving, viewModel::saveBatchEdit)
                },
                miuixTopBar = {
                    BatchEditTopBar(
                        enabled = !uiState.isSaving,
                        scrollBehavior = topAppBarScrollBehavior,
                        onBack = { if (!uiState.isSaving) navigator.popBackStack() },
                        onSave = viewModel::saveBatchEdit
                    )
                }
            ) { paddingValues ->
                BatchEditContent(
                    salt = salt,
                    tabs = tabs,
                    tabLabels = tabLabels,
                    pagerState = pagerState,
                    fieldBlocks = fieldBlocks,
                    collapsedFields = collapsedFields,
                    onFieldExpandedChange = viewModel::setFieldExpanded,
                    uiState = uiState,
                    previews = editPreviews,
                    paddingValues = paddingValues,
                    scrollBehavior = topAppBarScrollBehavior,
                    onTabSelected = { index ->
                        scope.launch {
                            expandedFabMenu = false
                            pagerState.animateScrollToPage(index)
                        }
                    },
                    onCustomValueChange = viewModel::setCustomFieldValue,
                    onKeepCustomField = viewModel::keepCustomField,
                    onSelectCustomValues = { key -> openValuePicker(BatchEditValueTarget.CustomTag(key)) { viewModel.getSelectedSongCustomTagValues(key) } },
                    onCoverClick = { showCoverMenu = true },
                    onRatingChange = viewModel::updateRating,
                    onResetRating = viewModel::resetRating,
                    onOffsetChange = viewModel::updateLyricsOffset,
                    onFieldValueChange = viewModel::updateField,
                    onSelectFieldValues = { field -> openValuePicker(BatchEditValueTarget.Field(field)) { viewModel.getSelectedSongFieldValues(field) } }
                )
            }
        },
        overlay = {
            ExpandableFabMenu(
                visible = currentTab == BatchEditTab.Config,
                expanded = expandedFabMenu,
                enabled = !uiState.isSaving,
                style = ExpandableFabMenuStyle.default().copy(mainIcon = LucideIcons.Plus),
                itemCount = 3,
                onExpandedChange = { expandedFabMenu = it }
            ) {
                FabMenuItem(
                    label = stringResource(R.string.action_add_custom_tag),
                    icon = LucideIcons.Plus,
                    iconTint = FabIconColors.blue,
                    enabled = !uiState.isSaving,
                    onClick = { expandedFabMenu = false; showAddCustomTagDialog = true }
                )
                FabMenuItem(
                    label = stringResource(R.string.edit_field_settings_title),
                    icon = LucideIcons.Settings,
                    iconTint = FabIconColors.amber,
                    enabled = !uiState.isSaving,
                    onClick = { expandedFabMenu = false; navigator.navigate(EditFieldSettingsDestination()) }
                )
                FabMenuItem(
                    label = stringResource(R.string.batch_edit_info_summary),
                    icon = LucideIcons.Info,
                    iconTint = FabIconColors.teal,
                    enabled = !uiState.isSaving,
                    onClick = { expandedFabMenu = false; showInfoDialog = true }
                )
            }
        },
    )

    BatchEditCoverMenuSheet(
        show = showCoverMenu,
        canRevert = uiState.coverUri != null || uiState.removeCover,
        onDismiss = { showCoverMenu = false },
        onChangeCover = {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onPickFromSongs = { coverPicker.open { viewModel.getSelectedSongCovers() } },
        onSameAlbum = {
            scope.launch {
                try {
                    viewModel.getSameAlbumCovers().firstOrNull()?.second?.let(::applyCoverSource)
                } catch (e: Exception) {
                    // 读不到同专辑封面时保持当前选择。
                }
            }
        },
        onRemove = viewModel::removeCover,
        onRevert = viewModel::revertCover
    )
    BatchEditCoverPickerSheet(
        show = coverPicker.visible,
        loading = rememberSheetValue(coverPicker.visible, coverPicker.loading),
        covers = coverPicker.items,
        onDismiss = coverPicker::dismiss,
        onPick = { option ->
            scope.launch {
                viewModel.getSelectedSongCover(option.sourceUri)?.let { cover ->
                    applyCoverSource(cover)
                    coverPicker.dismiss()
                }
            }
        }
    )
    BatchEditValueSheet(
        show = valuePicker.visible,
        title = when (val target = valueTarget) {
            is BatchEditValueTarget.Field -> stringResource(target.field.labelResId)
            is BatchEditValueTarget.CustomTag -> visibleFields
                .firstOrNull { it.code == EditFieldRegistry.customTagCode(target.key) }?.customTagTitle ?: target.key
            null -> ""
        },
        loading = rememberSheetValue(valuePicker.visible, valuePicker.loading),
        options = valuePicker.items,
        onDismiss = valuePicker::dismiss,
        onPick = { option ->
            val target = valueTarget
            if (target is BatchEditValueTarget.Field && target.field == BatchEditField.LYRICS) {
                valuePicker.loadWhileVisible({ viewModel.getSelectedSongLyrics(option.sourceUri) }) { lyrics ->
                    if (lyrics == null) {
                        onLoadFailed()
                    } else {
                        viewModel.updateField(target.field, lyrics)
                        valuePicker.dismiss()
                    }
                }
            } else {
                when (target) {
                    is BatchEditValueTarget.Field -> viewModel.updateField(target.field, option.value)
                    is BatchEditValueTarget.CustomTag -> viewModel.setCustomFieldValue(target.key, option.value)
                    null -> Unit
                }
                valuePicker.dismiss()
            }
        }
    )
    BatchEditSaveProgressSheet(
        state = uiState,
        onDismiss = { if (!uiState.isSaving) viewModel.closeSaveBottomSheet() },
        onDismissFinished = { if (uiState.saveSuccess == true) navigator.popBackStack() },
        onAbort = viewModel::abortSave,
        onClose = viewModel::closeSaveBottomSheet
    )
    if (salt) BatchEditSaltInfoDialog(showInfoDialog) { showInfoDialog = false }
    else BatchEditMiuixInfoDialog(showInfoDialog) { showInfoDialog = false }
    CustomTagInputDialog(
        show = showAddCustomTagDialog,
        onDismissRequest = { showAddCustomTagDialog = false },
        onConfirm = { key, value, name -> viewModel.addCustomFieldAndShow(key, value, name) }
    )
}
