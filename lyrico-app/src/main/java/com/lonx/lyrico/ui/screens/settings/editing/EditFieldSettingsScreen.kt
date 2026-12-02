package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.editfield.EditFieldDefinition
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.data.editfield.toEditFieldBlocks
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.ItemOrderState
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.screens.settings.EditFieldSettingsViewModel
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.FieldSongsDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState


/** 内置字段与自定义标签共用一份可排序列表。 */
@Composable
@Destination<RootGraph>(route = "edit_field_settings")
fun EditFieldSettingsScreen(navigator: DestinationsNavigator) {
    val viewModel: EditFieldSettingsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingCustomTag by remember { mutableStateOf<EditFieldDefinition?>(null) }
    var showEditCustomTagDialog by remember { mutableStateOf(false) }
    var pendingDeleteKey by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var componentKey by remember { mutableStateOf<String?>(null) }
    var showComponentSheet by remember { mutableStateOf(false) }
    var pendingFieldSongs by remember { mutableStateOf<EditFieldDefinition?>(null) }

    val blocks = remember(uiState.items) { uiState.items.map { it.field }.toEditFieldBlocks() }
    val blocksByKey = remember(blocks) { blocks.associateBy { it.key } }
    val itemsByCode = remember(uiState.items) { uiState.items.associateBy { it.field.code } }
    val selectedComponent = componentKey?.let(blocksByKey::get)
    val lazyListState = rememberLazyListState()
    val scrollBehavior = rememberPageScrollBehavior { lazyListState.canScrollBackward }
    val haptic = LocalHapticFeedback.current
    val savedOrder = remember(blocks) { blocks.map { it.key } }
    val orderState = remember { ItemOrderState(savedOrder) }
    val displayCodes = orderState.order
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        if (orderState.move(from.key, to.key)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    LaunchedEffect(savedOrder) { orderState.updateSaved(savedOrder) }
    val salt = LocalUiEngine.current == UiEngine.SALT
    val onReset = { showResetDialog = true }
    val onAdd = {
        viewModel.clearInputError()
        showAddDialog = true
    }

    PageScaffold(
        title = stringResource(R.string.edit_field_settings_title),
        onBack = { navigator.popBackStack() },
        actions = { EditFieldSettingsSaltActions(onReset, onAdd) },
        miuixTopBar = { EditFieldSettingsMiuixTopBar(scrollBehavior, navigator::popBackStack, onReset, onAdd) },
    ) { paddingValues ->
        val listContent = EditFieldSettingsList(
            uiState, reorderableState, displayCodes, blocksByKey, itemsByCode,
            onCheckedChange = { component, item, checked ->
                if (component != null) viewModel.setComponentEnabled(component.key, checked)
                else viewModel.setEnabled(item.field.code, checked)
            },
            onOpenSongs = { component, item ->
                navigator.navigate(FieldSongsDestination(fieldCode = item.field.code, component = component != null))
            },
            onEditCustomTag = { editingCustomTag = it.field; showEditCustomTagDialog = true },
            onDelete = { item -> EditFieldRegistry.customTagKeyOf(item.field.code)?.let { pendingDeleteKey = it } },
            onDragStarted = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
            onDragStopped = { viewModel.setBlockOrder(orderState.order) },
            onManageComponent = { componentKey = it.key; showComponentSheet = true },
        )
        if (salt) EditFieldSettingsSaltList(lazyListState, paddingValues, listContent)
        else EditFieldSettingsMiuixList(lazyListState, paddingValues, scrollBehavior, listContent)
    }

    AddCustomTagDialog(
        show = showAddDialog,
        availableKeys = uiState.availableKeys,
        error = uiState.inputError,
        onClearInputError = viewModel::clearInputError,
        onDismiss = { showAddDialog = false },
        onDismissFinished = viewModel::clearInputError,
        onConfirm = { typed, name -> scope.launch { if (viewModel.addCustomTag(typed, name)) showAddDialog = false } },
    )
    AddCustomTagDialog(
        show = showEditCustomTagDialog,
        editingKey = editingCustomTag?.let { EditFieldRegistry.customTagKeyOf(it.code) },
        initialName = editingCustomTag?.customName.orEmpty(),
        availableKeys = emptyList(),
        error = null,
        onClearInputError = {},
        onDismiss = { showEditCustomTagDialog = false },
        onDismissFinished = { if (!showEditCustomTagDialog) editingCustomTag = null },
        onConfirm = { key, name -> viewModel.setCustomTagName(key, name); showEditCustomTagDialog = false },
    )
    YesNoDialog(
        show = pendingDeleteKey != null,
        title = stringResource(R.string.custom_tag_delete_title),
        summary = stringResource(R.string.custom_tag_delete_message, pendingDeleteKey.orEmpty()),
        confirmText = stringResource(R.string.common_delete),
        onDismissRequest = { pendingDeleteKey = null },
        onConfirm = { pendingDeleteKey?.let(viewModel::removeCustomTag); pendingDeleteKey = null },
    )
    YesNoDialog(
        show = showResetDialog,
        title = stringResource(R.string.reset_to_default),
        summary = stringResource(R.string.edit_field_settings_reset_message),
        confirmText = stringResource(R.string.confirm),
        onDismissRequest = { showResetDialog = false },
        onConfirm = { viewModel.resetAll(); orderState.resetPending(); showResetDialog = false },
    )
    ComponentFieldsBottomSheet(
        show = showComponentSheet,
        component = selectedComponent,
        items = uiState.items,
        onEnabledChange = viewModel::setEnabled,
        onOrderChange = { codes -> componentKey?.let { viewModel.setComponentOrder(it, codes) } },
        onOpenSongs = { pendingFieldSongs = it; showComponentSheet = false },
        onDismissRequest = { showComponentSheet = false },
        onDismissFinished = {
            // 弹层完全关闭后再导航，避免成员列表在退出动画中仍然可见。
            if (!showComponentSheet) {
                componentKey = null
                pendingFieldSongs?.let { navigator.navigate(FieldSongsDestination(fieldCode = it.code)) }
                pendingFieldSongs = null
            }
        },
    )
}
