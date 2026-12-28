@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.storage

import android.os.SystemClock
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.cache.CacheCategory
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.card.miuixListCardColor
import com.lonx.lyrico.ui.components.card.miuixListCardEdge
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.icons.Check
import com.moriafly.salt.ui.icons.SaltIcons
import com.moriafly.salt.ui.icons.Uncheck
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CheckboxDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.NumberFormat
import kotlin.time.Duration.Companion.milliseconds
import com.moriafly.salt.ui.Icon as SaltIcon

@Composable
internal fun StorageDashboard(
    sizes: Map<CacheCategory, Long>,
    selectedCategories: Set<CacheCategory>,
    busy: Boolean,
    onBack: () -> Unit,
    onCategoryCheckedChange: (CacheCategory, Boolean) -> Unit,
    onClear: () -> Unit,
) {
    val listState = rememberLazyListState()
    val behavior = rememberPageScrollBehavior { listState.canScrollBackward }
    val palette = storagePalette()
    val loaded = sizes.isNotEmpty()
    val total = sizes.values.sum()
    val occupiedCategories = CacheCategory.entries
        .filter { (sizes[it] ?: 0L) > 0L }
        .sortedWith(compareByDescending<CacheCategory> { sizes[it] ?: 0L }.thenBy { it.ordinal })
    val selectedBytes = selectedCategories.sumOf { sizes[it] ?: 0L }
    PageScaffold(
        title = stringResource(R.string.storage_cache_title),
        onBack = onBack,
        miuixTopBar = {
            MiuixTopAppBar(
                title = stringResource(R.string.storage_cache_title),
                color = Color.Transparent,
                defaultWindowInsetsPadding = false,
                navigationIcon = {
                    MiuixTopBarIconButton(onClick = onBack) {
                        Icon(LucideIcons.ArrowLeft, stringResource(R.string.action_back))
                    }
                },
                scrollBehavior = behavior,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().pageScroll(behavior),
                contentPadding = scaffoldContentPadding(padding, topExtra = 12.dp,
                    bottomExtra = 24.dp, horizontalExtra = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item("overview") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CacheOverview(sizes, loaded, palette)
                    }
                }
                if (occupiedCategories.isNotEmpty()) {
                    item("categories") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val group = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            val surface = if (LocalUiEngine.current == UiEngine.MIUIX) group.miuixListCardEdge(16.dp) else group
                            Column(surface.background(palette.surface)) {
                                occupiedCategories.forEachIndexed { index, category ->
                                    if (index > 0) Box(Modifier.padding(start = 50.dp, end = 12.dp)
                                        .fillMaxWidth().height(1.dp).background(palette.track))
                                    CacheCategoryRow(category, sizes[category] ?: 0L, total, busy,
                                        selected = category in selectedCategories && (sizes[category] ?: 0L) > 0L,
                                        palette = palette,
                                        onCheckedChange = { onCategoryCheckedChange(category, it) })
                                }
                            }
                        }
                    }
                    item(key = "clear_button") {
                        CacheClearButton(
                            selectedBytes = selectedBytes,
                            onClick = onClear,
                            enabled = !busy && selectedBytes > 0L,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            // Overlay the progress below the toolbar without resizing the content or its actions.
            CacheClearProgress(busy, Modifier.fillMaxWidth()
                .padding(top = padding.calculateTopPadding()).height(3.dp).align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun CacheClearButton(
    selectedBytes: Long,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val baseStyle = PillButtonDefaults.style(PillButtonSize.Large)
    val labelStyle = baseStyle.textStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold)
    val baseColors = PillButtonDefaults.colors()
    val colors = baseColors.copy(
        containerColor = baseColors.selectedContainerColor,
        contentColor = baseColors.selectedContentColor,
    )
    PillButton(
        text = stringResource(R.string.storage_cache_clear_selected),
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        style = baseStyle.copy(
            height = 48.dp,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            shape = CircleShape,
            spacing = 10.dp,
            textStyle = labelStyle,
            selectedTextStyle = labelStyle,
        ),
        colors = colors,
        trailing = {
            BasicText(
                Formatter.formatShortFileSize(context, selectedBytes),
                style = baseStyle.textStyle.copy(
                    color = colors.contentColor(selected = false, enabled = enabled),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
            )
        },
    )
}

/** Brief cleanups do not flash a progress bar; background usage refreshes stay silent. */
@Composable
private fun CacheClearProgress(busy: Boolean, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    var shownAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(busy) {
        if (busy) {
            if (!visible) {
                delay(200L.milliseconds)
                shownAt = SystemClock.elapsedRealtime()
                visible = true
            }
        } else if (visible) {
            delay((400L - (SystemClock.elapsedRealtime() - shownAt)).coerceAtLeast(0L).milliseconds)
            visible = false
        }
    }
    val refreshing = stringResource(R.string.storage_cache_clearing)
    Box(modifier) {
        if (visible) AppLinearProgressIndicator(
            modifier = Modifier.fillMaxSize().semantics { contentDescription = refreshing },
        )
    }
}

@Composable
private fun CacheOverview(
    sizes: Map<CacheCategory, Long>,
    loaded: Boolean,
    palette: StoragePalette,
) {
    val context = LocalContext.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        val diameter = minOf(maxWidth, 196.dp * LocalDensity.current.fontScale.coerceAtLeast(1f))
        Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
            CacheUsageChart(sizes, Modifier.fillMaxSize())
            Column(Modifier.width(diameter * 0.6f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText(if (loaded) Formatter.formatShortFileSize(context, sizes.values.sum()) else "—",
                    style = palette.title.copy(fontWeight = FontWeight.Medium, color = palette.text,
                        textAlign = TextAlign.Center), maxLines = 1)
                BasicText(stringResource(R.string.storage_cache_usage),
                    style = palette.secondary.copy(textAlign = TextAlign.Center), maxLines = 1)
            }
        }
    }
}

@Composable
private fun CacheCategoryRow(
    category: CacheCategory,
    bytes: Long,
    total: Long,
    busy: Boolean,
    selected: Boolean,
    palette: StoragePalette,
    onCheckedChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val color = cacheCategoryTone(category.ordinal).color()
    val fraction = if (total == 0L) 0f else (bytes.toDouble() / total).toFloat()
    val label = stringResource(category.labelRes)
    val percent = NumberFormat.getPercentInstance().apply { maximumFractionDigits = 1 }.format(fraction.toDouble())
    val enabled = !busy && bytes > 0L
    val checkboxColor = if (enabled) color else color.copy(alpha = 0.38f)
    val verticalPadding = if (LocalUiEngine.current == UiEngine.MIUIX) 18.dp else 16.dp
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
        .padding(horizontal = 12.dp, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        when (LocalUiEngine.current) {
            UiEngine.SALT -> SaltIcon(
                painter = rememberVectorPainter(if (selected) SaltIcons.Check else SaltIcons.Uncheck),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = checkboxColor,
            )
            UiEngine.MIUIX -> Checkbox(
                state = if (selected) ToggleableState.On else ToggleableState.Off,
                enabled = enabled,
                // Native Checkbox has a fixed 26dp layout; reduce its visual size to 22dp.
                modifier = Modifier.scale(22f / 26f)
                    .border(1.5.dp, checkboxColor, CircleShape).clearAndSetSemantics { },
                colors = CheckboxDefaults.checkboxColors(
                    checkedBackgroundColor = color,
                    uncheckedBackgroundColor = Color.Transparent,
                    disabledCheckedBackgroundColor = checkboxColor,
                    disabledUncheckedBackgroundColor = Color.Transparent,
                    checkedForegroundColor = Color.White,
                    disabledCheckedForegroundColor = Color.White,
                ),
                onClick = { onCheckedChange(!selected) },
            )
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            BasicText(label, Modifier.weight(1f, fill = false),
                style = palette.secondary.copy(color = palette.text, fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(percent, style = palette.secondary, maxLines = 1)
        }
        BasicText(Formatter.formatShortFileSize(context, bytes),
            style = palette.secondary.copy(color = palette.text, fontWeight = FontWeight.Medium), maxLines = 1)
    }
}

private data class StoragePalette(val surface: Color, val track: Color, val text: Color,
    val title: TextStyle, val secondary: TextStyle)

@Composable
private fun storagePalette(): StoragePalette = when (LocalUiEngine.current) {
    UiEngine.SALT -> StoragePalette(SaltTheme.colors.subBackground, SaltTheme.colors.stroke, SaltTheme.colors.text,
        SaltTheme.textStyles.largeTitle,
        SaltTheme.textStyles.main.copy(color = SaltTheme.colors.subText))
    UiEngine.MIUIX -> StoragePalette(miuixListCardColor(), MiuixTheme.colorScheme.surfaceContainerHighest,
        MiuixTheme.colorScheme.onSurface, MiuixTheme.textStyles.title3,
        MiuixTheme.textStyles.body1.copy(color = MiuixTheme.colorScheme.onSurfaceVariantSummary))
}
