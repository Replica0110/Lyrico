package com.lonx.lyrico.ui.screens.settings.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.cache.CacheCategory
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Composable
@Destination<RootGraph>(route = "settings_storage")
fun StorageSettingsScreen(navigator: DestinationsNavigator) {
    val viewModel = settingsViewModelWithEvents()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.cacheBusy.collectAsStateWithLifecycle()
    var selection by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var pendingClear by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var showConfirmation by rememberSaveable { mutableStateOf(false) }
    val sizes = state.categorizedCacheSize
    val selectedCategories = CacheCategory.entries.filter { category ->
        selection?.contains(category.name) ?: ((sizes[category] ?: 0L) > 0L)
    }.toSet()
    LaunchedEffect(sizes) {
        // Initialize once, distinguishing a deliberate empty selection from an unloaded page.
        if (selection == null && sizes.isNotEmpty()) {
            selection = CacheCategory.entries.filter { (sizes[it] ?: 0L) > 0L }.map { it.name }
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshCache()
        onPauseOrDispose { }
    }
    StorageDashboard(
        sizes = sizes,
        selectedCategories = selectedCategories,
        busy = busy,
        onBack = { navigator.popBackStack() },
        onCategoryCheckedChange = { category, checked ->
            val current = (selection ?: selectedCategories.map { it.name }).toSet()
            selection = (if (checked) current + category.name else current - category.name).toList()
        },
        onClear = {
            val current = selection ?: selectedCategories.map { it.name }
            pendingClear = CacheCategory.entries.filter { it.name in current && (sizes[it] ?: 0L) > 0L }.map { it.name }
            if (pendingClear.isNotEmpty()) showConfirmation = true
        },
    )
    YesNoDialog(
        show = showConfirmation,
        title = stringResource(R.string.clear_cache),
        summary = stringResource(R.string.storage_cache_clear_confirmation),
        confirmText = stringResource(R.string.storage_cache_clear_action),
        confirmEnabled = !busy && pendingClear.isNotEmpty(),
        onDismissRequest = { showConfirmation = false },
        onDismissFinished = { if (!showConfirmation) pendingClear = emptyList() },
        onConfirm = {
            val categories = CacheCategory.entries.filter { it.name in pendingClear }.toSet()
            viewModel.clearCache(categories)
            showConfirmation = false
        },
    )
}

internal fun cacheCategoryTone(index: Int): PreferenceIconTone =
    listOf(PreferenceIconTone.Appearance, PreferenceIconTone.Tools, PreferenceIconTone.Library,
        PreferenceIconTone.Lyrics, PreferenceIconTone.Pink, PreferenceIconTone.Teal,
        PreferenceIconTone.Orange, PreferenceIconTone.Gold)[index]
